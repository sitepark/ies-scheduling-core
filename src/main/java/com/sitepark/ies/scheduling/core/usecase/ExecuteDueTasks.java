package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.value.Misfire;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.NextRunCalculator;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.scheduling.core.port.TaskRunHistory;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.jspecify.annotations.Nullable;

/**
 * Runs the tasks whose point in time has come. It is called once a minute and holds the claims of
 * the runs it started.
 *
 * <ul>
 *   <li>Each task is claimed atomically, so that two schedulers on one database never run it both,
 *       and a task never runs twice at the same time.
 *   <li>Each claimed task runs as a job of its own on the given executor, so that a long run does
 *       not hold up the others.
 *   <li>The claims of the running tasks get a heartbeat on every call. A claim without a heartbeat
 *       for {@link #STALE_HEARTBEAT} (e.g. after a crash) is put back and runs again.
 *   <li>A one-time task ends done or failed. A recurring task waits for its next point in time
 *       again; a point in time that passed while it ran is noted as skipped.
 *   <li>A recurring task that missed its point in time by more than {@link #MISFIRE_GRACE} (e.g.
 *       while the IES was stopped) is skipped or runs once, as its misfire says. A one-time task
 *       always runs, however late.
 * </ul>
 *
 * <p>There is no automatic retry of a failed task.
 */
@SuppressWarnings({
  "PMD.AvoidCatchingGenericException",
  "PMD.CouplingBetweenObjects",
  "PMD.AvoidInstantiatingObjectsInLoops",
  "PMD.DoNotUseThreads"
})
public final class ExecuteDueTasks {

  private static final Logger LOGGER = LogManager.getLogger();

  /** After this time without a heartbeat a running task counts as left behind. */
  static final Duration STALE_HEARTBEAT = Duration.ofMinutes(5);

  /** A recurring task this late counts as missed. */
  static final Duration MISFIRE_GRACE = Duration.ofMinutes(2);

  /** The number of tasks claimed at once. */
  static final int BATCH = 100;

  /** The longest error text a task keeps. */
  static final int MAX_ERROR = 1024;

  private final ScheduledTaskRepository repository;
  private final TaskTypeRegistry types;
  private final NextRunCalculator nextRunCalculator;
  private final TaskRunHistory history;
  private final Clock clock;

  /** The tokens of the claims with running tasks, and how many of their tasks still run. */
  private final Map<String, AtomicInteger> activeClaims = new ConcurrentHashMap<>();

  @Inject
  public ExecuteDueTasks(
      ScheduledTaskRepository repository,
      TaskTypeRegistry types,
      NextRunCalculator nextRunCalculator,
      TaskRunHistory history,
      Clock clock) {
    this.repository = repository;
    this.types = types;
    this.nextRunCalculator = nextRunCalculator;
    this.history = history;
    this.clock = clock;
  }

  /**
   * Renews the heartbeat of the own running tasks, puts left-behind ones back and starts the due
   * ones.
   *
   * @param executor runs each claimed task
   * @return what the call did
   */
  public Result execute(Executor executor) {
    Instant now = this.clock.instant();
    Set<String> tokens = Set.copyOf(this.activeClaims.keySet());
    if (!tokens.isEmpty()) {
      this.repository.heartbeat(tokens, now);
    }
    int released = this.repository.releaseStaleClaims(now.minus(STALE_HEARTBEAT));
    int started = 0;
    int claimed;
    do {
      String token = UUID.randomUUID().toString();
      claimed = this.repository.claimDue(now, token, BATCH);
      List<ScheduledTask> tasks = claimed == 0 ? List.of() : this.repository.getClaimed(token);
      if (!tasks.isEmpty()) {
        this.activeClaims.put(token, new AtomicInteger(tasks.size()));
      }
      for (ScheduledTask task : tasks) {
        String id = task.id().orElse("?");
        try {
          executor.execute(() -> this.runClaimed(task, token));
          started++;
        } catch (RuntimeException e) {
          // the claim stays without heartbeat and is put back later
          LOGGER.error("task {} could not be started", id, e);
          this.release(token);
        }
      }
    } while (claimed == BATCH);
    return new Result(started, released);
  }

  /** The number of the own tasks that are running. */
  public int running() {
    return this.activeClaims.values().stream().mapToInt(AtomicInteger::get).sum();
  }

  private void runClaimed(ScheduledTask task, String token) {
    try {
      this.run(task);
    } catch (RuntimeException e) {
      String id = task.id().orElse("?");
      LOGGER.error("task {} could not be ended", id, e);
    } finally {
      this.release(token);
    }
  }

  private void release(String token) {
    AtomicInteger open = this.activeClaims.get(token);
    if (open != null && open.decrementAndGet() <= 0) {
      this.activeClaims.remove(token);
    }
  }

  private void run(ScheduledTask task) {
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

    TaskRun run = this.history.started(task, cause, start);
    TaskResult result = this.runType(task, cause, planned);
    Instant end = this.clock.instant();
    this.history.finished(run, result, end);

    TaskResultStatus status =
        result.status() == TaskResult.Status.DONE ? TaskResultStatus.DONE : TaskResultStatus.FAILED;
    String error = result.errorIfAny().map(ExecuteDueTasks::truncate).orElse(null);
    if (task.trigger() instanceof TaskTrigger.Cron cron) {
      Instant during = this.next(cron, start);
      if (during != null && during.isBefore(end)) {
        this.history.skipped(task, "the previous run was still busy", end);
      }
      this.repository.reschedule(id, this.next(cron, end), status, end, error);
    } else {
      this.repository.finishOnce(id, status, end, error);
    }
  }

  private TaskResult runType(ScheduledTask task, RunCause cause, Instant planned) {
    String id = task.id().orElseThrow();
    String typeId = task.type();
    Optional<ScheduledTaskType> type = this.types.get(typeId);
    if (type.isEmpty()) {
      LOGGER.warn("task {} has the unknown type {}", id, typeId);
      return TaskResult.failed("unknown task type " + typeId);
    }
    try {
      return type.get().run(new RunContext(id, task.name(), task.parameters(), cause, planned));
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

  /**
   * What one call did.
   *
   * @param started the tasks claimed and started
   * @param released the left-behind claims put back
   */
  public record Result(int started, int released) {}

  private record RunContext(
      String taskId,
      String taskName,
      Map<String, Object> parameters,
      RunCause cause,
      Instant scheduledFor)
      implements TaskRunContext {}
}
