package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NEXT;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NOW;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.ONCE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.api.RunMode;
import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.exception.EntryActionReadOnlyException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskAlreadyRunningException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskRunNotFoundException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskTypeNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.RunState;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.CurrentUser;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.scheduling.core.port.TaskRunExecutor;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings({
  "PMD.UnitTestContainsTooManyAsserts",
  "PMD.ExcessiveImports",
  "PMD.TooManyMethods",
  "PMD.LawOfDemeter"
})
class RunScheduledTaskTest {

  private ScheduledTaskRepository repository;
  private RecordingHistory history;
  private MutableClock clock;
  private TaskRunner runner;
  private final List<Runnable> jobs = new ArrayList<>();
  private final TaskRunExecutor executor = this.jobs::add;
  private AccessControl access;
  private CurrentUser currentUser;
  private ScheduledTaskType type;
  private ContextRecorder contexts;
  private final RecordingBackground background = new RecordingBackground();

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.history = new RecordingHistory();
    this.clock = new MutableClock(NOW);
    this.access = Fixtures.allowAll();
    this.currentUser = mock();
    when(this.currentUser.userId()).thenReturn(Optional.of("5"));
    this.contexts = new ContextRecorder();
    this.type = this.contexts;
    this.runner = this.newRunner();
  }

  private TaskRunner newRunner() {
    return new TaskRunner(
        this.repository,
        new TaskTypeRegistry(Set.of(this.type)),
        Fixtures.calculator(),
        this.history,
        this.background,
        notice -> {},
        this.clock);
  }

  private RunScheduledTask newRun() {
    return new RunScheduledTask(
        this.repository,
        this.runner,
        new TaskTypeRegistry(Set.of(this.type)),
        new TaskPreparer(Fixtures.calculator(), new TaskTypeRegistry(Set.of(this.type))),
        this.executor,
        this.access,
        this.currentUser,
        this.clock);
  }

  private void stored(ScheduledTask task) {
    when(this.repository.get("7")).thenReturn(Optional.of(task));
    when(this.repository.claim(eq("7"), anyString(), any())).thenReturn(true);
  }

  @Test
  void theRunStartsAtOnceAndWorksAsynchronously() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());

    TaskRun run = this.newRun().execute("7");

    assertThat(run.state()).as("running").isEqualTo(RunState.RUNNING);
    assertThat(run.cause()).as("cause").isEqualTo(RunCause.MANUAL);
    assertThat(run.startedBy()).as("starter").isEqualTo("5");
    assertThat(this.jobs).as("one job queued").hasSize(1);
    assertThat(this.contexts.contexts).as("nothing ran yet").isEmpty();
  }

  @Test
  void theClaimGetsAHeartbeatWhileTheJobIsQueuedAndRuns() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());

    this.newRun().execute("7");

    assertThat(this.runner.tokens()).as("heartbeat while it waits").hasSize(1);
    this.jobs.get(0).run();
    assertThat(this.runner.tokens()).as("no heartbeat after the end").isEmpty();
    assertThat(this.contexts.contexts).as("ran once").hasSize(1);
    assertThat(this.contexts.contexts.get(0).cause()).as("cause").isEqualTo(RunCause.MANUAL);
  }

  @Test
  void aRecurringTaskKeepsItsFutureNextRun() {
    Instant future = NEXT.plusSeconds(600);
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(future).build());

    this.newRun().execute("7");
    this.jobs.get(0).run();

    verify(this.repository)
        .reschedule("7", future, TaskResultStatus.DONE, this.clock.instant(), null);
  }

  @Test
  void aOneTimeTaskEndsLikeAScheduledRun() {
    this.stored(Fixtures.task("7", "recorder", ONCE).nextRun(Fixtures.LATER).build());

    this.newRun().execute("7");
    this.jobs.get(0).run();

    verify(this.repository).finishOnce("7", TaskResultStatus.DONE, this.clock.instant(), null);
  }

  @Test
  void aRunningTaskIsRefused() {
    when(this.repository.get("7"))
        .thenReturn(Optional.of(Fixtures.task("7", "recorder", CRON).build()));
    when(this.repository.claim(eq("7"), anyString(), any())).thenReturn(false);
    RunScheduledTask run = this.newRun();

    assertThatThrownBy(() -> run.execute("7")).isInstanceOf(TaskAlreadyRunningException.class);
    assertThat(this.jobs).as("nothing queued").isEmpty();
    assertThat(this.runner.tokens()).as("no heartbeat").isEmpty();
  }

  @Test
  void anUnknownTaskTypeAnEntryActionAndAMissingTaskAreRefused() {
    RunScheduledTask run = this.newRun();
    assertThatThrownBy(() -> run.execute("7")).isInstanceOf(TaskNotFoundException.class);

    this.stored(Fixtures.task("7", "gone", CRON).build());
    assertThatThrownBy(() -> run.execute("7")).isInstanceOf(TaskTypeNotFoundException.class);

    this.stored(Fixtures.task("7", EntryActionTaskType.ID, ONCE).build());
    assertThatThrownBy(() -> run.execute("7")).isInstanceOf(EntryActionReadOnlyException.class);
    verify(this.repository, never()).claim(anyString(), anyString(), any());
  }

  @Test
  void withoutRightItIsDenied() {
    this.access = Fixtures.denyAll();
    RunScheduledTask run = this.newRun();

    assertThatThrownBy(() -> run.execute("7")).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void aRunCanBeCanceledWhileItRuns() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());
    this.contexts.cancelDuringRun = new CancelTaskRun(this.runner, this.access);
    this.contexts.history = this.history;

    this.newRun().execute("7");
    this.jobs.get(0).run();

    verify(this.repository)
        .reschedule(
            eq("7"), any(), eq(TaskResultStatus.CANCELED), eq(this.clock.instant()), eq(null));
    assertThat(this.history.runs.get(0).state()).as("history").isEqualTo(RunState.CANCELED);
  }

  @Test
  void aTypeOfTheBackgroundRunsAsBackgroundExecution() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());
    this.contexts.mode = RunMode.BACKGROUND;

    this.newRun().execute("7");
    this.jobs.get(0).run();

    assertThat(this.background.runIds)
        .as("run handed to the background")
        .containsExactly(this.history.lastStartedId());
    assertThat(this.history.runs.get(0).executionId())
        .as("the run keeps the id of its background execution")
        .isEqualTo(RecordingBackground.EXECUTION);
  }

  @Test
  void anInlineTypeRunsWithoutBackgroundExecution() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());

    this.newRun().execute("7");
    this.jobs.get(0).run();

    assertThat(this.background.runIds).as("nothing handed to the background").isEmpty();
    assertThat(this.history.runs.get(0).executionId()).as("no background execution").isNull();
  }

  @Test
  void anInlineTypeCanReportItsOwnBackgroundExecution() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());
    this.contexts.execution = "own-execution";

    this.newRun().execute("7");
    this.jobs.get(0).run();

    assertThat(this.background.runIds).as("nothing handed to the background").isEmpty();
    assertThat(this.history.runs.get(0).executionId())
        .as("the run keeps the reported execution")
        .isEqualTo("own-execution");
  }

  @Test
  void aSkippedRunIsNotedAsSkipped() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());
    this.contexts.skip = "switched off";

    this.newRun().execute("7");
    this.jobs.get(0).run();

    verify(this.repository)
        .reschedule(
            eq("7"),
            any(),
            eq(TaskResultStatus.SKIPPED),
            eq(this.clock.instant()),
            eq("switched off"));
    assertThat(this.history.runs.get(0).state()).as("history").isEqualTo(RunState.SKIPPED);
    assertThat(this.history.runs.get(0).error()).as("reason").isEqualTo("switched off");
  }

  @Test
  void aRunInTheBackgroundCanBeCanceledByTheScheduling() {
    this.stored(Fixtures.task("7", "recorder", CRON).nextRun(NEXT.plusSeconds(600)).build());
    this.contexts.mode = RunMode.BACKGROUND;
    this.contexts.cancelDuringRun = new CancelTaskRun(this.runner, this.access);
    this.contexts.history = this.history;

    this.newRun().execute("7");
    this.jobs.get(0).run();

    assertThat(this.history.runs.get(0).state()).as("history").isEqualTo(RunState.CANCELED);
  }

  @Test
  void anUnknownRunCannotBeCanceled() {
    CancelTaskRun cancel = new CancelTaskRun(this.runner, this.access);

    assertThatThrownBy(() -> cancel.execute("nope")).isInstanceOf(TaskRunNotFoundException.class);
  }

  @Test
  void cancelingNeedsTheRightToRun() {
    CancelTaskRun cancel = new CancelTaskRun(this.runner, Fixtures.denyAll());

    assertThatThrownBy(() -> cancel.execute("nope")).isInstanceOf(AccessDeniedException.class);
  }

  /** A type that records its contexts and cancels itself on request. */
  private static final class ContextRecorder implements ScheduledTaskType {

    private final List<TaskRunContext> contexts = new ArrayList<>();
    private CancelTaskRun cancelDuringRun;
    private RecordingHistory history;
    private RunMode mode = RunMode.INLINE;
    private String execution;
    private String skip;

    @Override
    public String id() {
      return "recorder";
    }

    @Override
    public RunMode runMode() {
      return this.mode;
    }

    @Override
    public TaskResult run(TaskRunContext context) {
      this.contexts.add(context);
      if (this.execution != null) {
        context.executionStarted(this.execution);
      }
      if (this.skip != null) {
        return TaskResult.skipped(this.skip);
      }
      if (this.cancelDuringRun != null) {
        this.cancelDuringRun.execute(this.history.lastStartedId());
        if (context.isCanceled()) {
          return TaskResult.canceled(Map.of());
        }
      }
      return TaskResult.done(Map.of());
    }
  }
}
