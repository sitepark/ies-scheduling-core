package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.api.RunMode;
import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskOutcome;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.value.Misfire;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotice;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.BackgroundTaskRunner;
import com.sitepark.ies.scheduling.core.port.NextRunCalculator;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.scheduling.core.port.TaskNotifier;
import com.sitepark.ies.scheduling.core.port.TaskRunHistory;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

/**
 * Runs claimed tasks and holds the state of the runs of this instance: the claims that get a
 * heartbeat and the runs that can be canceled. The scheduled runs of {@link ExecuteDueTasks} and
 * the runs by hand of {@link RunScheduledTask} share it, so that both get a heartbeat.
 *
 * <p>It must exist once per instance.
 */
@Singleton
@SuppressWarnings({
  "PMD.AvoidCatchingGenericException",
  "PMD.TooManyMethods",
  "PMD.DoNotUseThreads",
  "PMD.CouplingBetweenObjects",
  "PMD.ExcessiveImports"
})
public final class TaskRunner {

  private static final Logger LOGGER = LogManager.getLogger();

  /** A recurring task this late counts as missed. */
  static final Duration MISFIRE_GRACE = Duration.ofMinutes(2);

  /** The longest error text a task keeps. */
  static final int MAX_ERROR = 1024;

  private final ScheduledTaskRepository repository;
  private final TaskTypeRegistry types;
  private final NextRunCalculator nextRunCalculator;
  private final TaskRunHistory history;
  private final BackgroundTaskRunner background;
  private final TaskNotifier notifier;
  private final Clock clock;

  /** The tokens of the claims with running tasks, and how many of their tasks still run. */
  private final Map<String, AtomicInteger> activeClaims = new ConcurrentHashMap<>();

  /** The cancel flags of the running runs, by run id. */
  private final Map<String, AtomicBoolean> cancelFlags = new ConcurrentHashMap<>();

  @Inject
  public TaskRunner(
      ScheduledTaskRepository repository,
      TaskTypeRegistry types,
      NextRunCalculator nextRunCalculator,
      TaskRunHistory history,
      BackgroundTaskRunner background,
      TaskNotifier notifier,
      Clock clock) {
    this.repository = repository;
    this.types = types;
    this.nextRunCalculator = nextRunCalculator;
    this.history = history;
    this.background = background;
    this.notifier = notifier;
    this.clock = clock;
  }

  /** Notes that the tasks of a claim run and need a heartbeat. */
  void track(String token, int tasks) {
    this.activeClaims.put(token, new AtomicInteger(tasks));
  }

  /** Notes that one task of the claim ended; the claim needs no heartbeat after its last one. */
  void release(String token) {
    AtomicInteger open = this.activeClaims.get(token);
    if (open != null && open.decrementAndGet() <= 0) {
      this.activeClaims.remove(token);
    }
  }

  /** The tokens of the claims that need a heartbeat. */
  Set<String> tokens() {
    return Set.copyOf(this.activeClaims.keySet());
  }

  /** The number of the own tasks that are running. */
  int running() {
    return this.activeClaims.values().stream().mapToInt(AtomicInteger::get).sum();
  }

  /**
   * Asks a run of this instance to cancel. The run stops when its type notices it.
   *
   * @return whether the run is running here
   */
  public boolean cancel(String runId) {
    AtomicBoolean flag = this.cancelFlags.get(runId);
    if (flag == null) {
      return false;
    }
    flag.set(true);
    return true;
  }

  /** Runs a task that was claimed because its point in time came. */
  void runScheduled(ScheduledTask task) {
    String id = task.id().orElseThrow(() -> new IllegalArgumentException("task has no id"));
    Instant start = this.clock.instant();
    Instant planned = task.nextRun().orElse(start);
    RunCause cause = RunCause.SCHEDULE;
    if (task.trigger() instanceof TaskTrigger.Cron cron
        && planned.isBefore(start.minus(MISFIRE_GRACE))) {
      if (task.misfire() == Misfire.SKIP) {
        this.history.skipped(task, "missed the point in time " + planned, start);
        this.repository.reschedule(
            id, this.next(cron, start), TaskResultStatus.SKIPPED, start, null);
        return;
      }
      cause = RunCause.CATCH_UP;
    }
    TaskRun run = this.history.started(task, cause, null, start);
    this.run(task, run, cause, planned);
  }

  /** Notes the start of a run by hand; {@link #runStarted} then does the work. */
  TaskRun startManual(ScheduledTask task, @Nullable String user) {
    return this.history.started(task, RunCause.MANUAL, user, this.clock.instant());
  }

  /** Runs a claimed task whose run {@link #startManual} noted. */
  void runStarted(ScheduledTask task, TaskRun run) {
    this.run(task, run, RunCause.MANUAL, this.clock.instant());
  }

  private void run(ScheduledTask task, TaskRun run, RunCause cause, Instant planned) {
    String id = task.id().orElseThrow();
    AtomicBoolean canceled = new AtomicBoolean();
    this.cancelFlags.put(run.runId(), canceled);
    Instant start = run.startedAt();
    TaskResult result;
    try {
      result = this.runType(task, run, cause, planned, canceled);
    } finally {
      this.cancelFlags.remove(run.runId());
    }
    Instant end = this.clock.instant();
    this.history.finished(run, result, end);

    TaskResultStatus status =
        switch (result.status()) {
          case DONE -> TaskResultStatus.DONE;
          case FAILED -> TaskResultStatus.FAILED;
          case CANCELED -> TaskResultStatus.CANCELED;
          case SKIPPED -> TaskResultStatus.SKIPPED;
        };
    String error = result.errorIfAny().map(TaskRunner::truncate).orElse(null);
    ScheduledTask current = this.end(task, cause, start, end, status, error);
    LOGGER.debug("task {} ended with {}", id, status);
    this.notify(current, run, result, end);
  }

  /**
   * Tells the recipients of the task about the run, if its notification asks for it. A failure is
   * only logged: the run is over and keeps its result.
   */
  private void notify(ScheduledTask task, TaskRun run, TaskResult result, Instant end) {
    Optional<TaskNotification> notification = task.notification();
    TaskOutcome outcome = result.outcome().orElse(null);
    if (notification.isEmpty() || !notification.get().notifyOn().includes(outcome)) {
      return;
    }
    String messageType =
        this.types
            .get(task.type())
            .map(ScheduledTaskType::notificationMessageType)
            .orElse(ScheduledTaskType.DEFAULT_NOTIFICATION_MESSAGE_TYPE);
    try {
      this.notifier.notify(new TaskNotice(task, run, result, outcome, end, messageType));
    } catch (RuntimeException e) {
      if (LOGGER.isWarnEnabled()) {
        LOGGER.warn(
            "the notification of the run {} of task {} failed", run.runId(), run.taskId(), e);
      }
    }
  }

  /**
   * Ends the run. The task is read again, because it may have been changed while it ran: the next
   * run follows its trigger as it is now.
   *
   * @return the task as it is now
   */
  private ScheduledTask end(
      ScheduledTask task,
      RunCause cause,
      Instant start,
      Instant end,
      TaskResultStatus status,
      @Nullable String error) {
    String id = task.id().orElseThrow();
    ScheduledTask current = this.repository.get(id).orElse(task);
    Instant keep = current.nextRun().filter(n -> n.isAfter(end)).orElse(null);
    if (current.trigger() instanceof TaskTrigger.Cron cron) {
      this.noteOverlap(task, cron, cause, start, end);
      Instant next = keep != null ? keep : this.next(cron, end);
      this.repository.reschedule(id, next, status, end, error);
    } else if (current.trigger().equals(task.trigger())) {
      this.repository.finishOnce(id, status, end, error);
    } else {
      this.repository.reschedule(id, keep, status, end, error);
    }
    return current;
  }

  /** Notes a point in time that passed while a scheduled run was busy. */
  private void noteOverlap(
      ScheduledTask task, TaskTrigger.Cron cron, RunCause cause, Instant start, Instant end) {
    if (cause == RunCause.MANUAL) {
      return;
    }
    Instant during = this.next(cron, start);
    if (during != null && during.isBefore(end)) {
      this.history.skipped(task, "the previous run was still busy", end);
    }
  }

  private TaskResult runType(
      ScheduledTask task, TaskRun run, RunCause cause, Instant planned, AtomicBoolean canceled) {
    String id = task.id().orElseThrow();
    String typeId = task.type();
    Optional<ScheduledTaskType> type = this.types.get(typeId);
    if (type.isEmpty()) {
      LOGGER.warn("task {} has the unknown type {}", id, typeId);
      return TaskResult.failed("unknown task type " + typeId);
    }
    RunContext context =
        new RunContext(
            id,
            task.name(),
            task.parameters(),
            cause,
            planned,
            canceled,
            executionId -> this.history.attached(run.runId(), executionId));
    try {
      if (type.get().runMode() == RunMode.BACKGROUND) {
        return this.background.run(
            run,
            type.get(),
            context,
            executionId -> this.history.attached(run.runId(), executionId));
      }
      return type.get().run(context);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return failed(id, e);
    } catch (Exception e) {
      return failed(id, e);
    }
  }

  private static TaskResult failed(String id, Exception e) {
    LOGGER.warn("task {} failed", id, e);
    String message = e.getMessage();
    return TaskResult.failed(message == null ? e.getClass().getName() : message);
  }

  /** The next point in time; none for an expression that is invalid or has no further one. */
  private @Nullable Instant next(TaskTrigger.Cron cron, Instant after) {
    try {
      return this.nextRunCalculator.next(cron, after).orElse(null);
    } catch (IllegalArgumentException e) {
      String expression = cron.expression();
      LOGGER.warn("invalid cron expression {}", expression, e);
      return null;
    }
  }

  private static String truncate(String error) {
    return error.length() <= MAX_ERROR ? error : error.substring(0, MAX_ERROR);
  }

  private record RunContext(
      String taskId,
      String taskName,
      Map<String, Object> parameters,
      RunCause cause,
      Instant scheduledFor,
      AtomicBoolean canceled,
      Consumer<String> executions)
      implements TaskRunContext {

    @Override
    public boolean isCanceled() {
      return this.canceled.get();
    }

    @Override
    public void executionStarted(String executionId) {
      this.executions.accept(executionId);
    }
  }
}
