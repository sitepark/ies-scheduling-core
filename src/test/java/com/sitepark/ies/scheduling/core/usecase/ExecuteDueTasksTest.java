package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.value.Misfire;
import com.sitepark.ies.scheduling.core.domain.value.RunState;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.NextRunCalculator;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.scheduling.core.port.TaskRunHistory;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings({
  "PMD.UnitTestContainsTooManyAsserts",
  "PMD.TooManyMethods",
  "PMD.ExcessiveImports",
  "PMD.LawOfDemeter",
  "PMD.DoNotUseThreads",
  "PMD.ControlFlowInTest",
  "PMD.AvoidFieldNameMatchingMethodName"
})
class ExecuteDueTasksTest {

  private static final Instant NOW = Instant.parse("2026-12-04T10:00:05Z");
  private static final Instant NEXT = Instant.parse("2026-12-04T10:10:00Z");
  private static final TaskTrigger.Cron EVERY_TEN_MINUTES =
      new TaskTrigger.Cron("0 */10 * * * *", ZoneId.of("Europe/Berlin"));
  private static final Executor DIRECT = Runnable::run;

  private ScheduledTaskRepository repository;
  private NextRunCalculator nextRunCalculator;
  private RecordingHistory history;
  private FakeType type;
  private MutableClock clock;
  private ExecuteDueTasks execute;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.nextRunCalculator = mock();
    this.history = new RecordingHistory();
    this.type = new FakeType();
    this.clock = new MutableClock(NOW);
    this.execute =
        new ExecuteDueTasks(
            this.repository,
            new TaskTypeRegistry(Set.of(this.type)),
            this.nextRunCalculator,
            this.history,
            this.clock);
    when(this.nextRunCalculator.next(eq(EVERY_TEN_MINUTES), any())).thenReturn(Optional.of(NEXT));
  }

  private void claim(ScheduledTask... tasks) {
    when(this.repository.claimDue(eq(NOW), anyString(), anyInt())).thenReturn(tasks.length, 0);
    when(this.repository.getClaimed(anyString())).thenReturn(List.of(tasks));
  }

  private static ScheduledTask once() {
    return ScheduledTask.builder()
        .id("7")
        .type("fake")
        .name("Once")
        .trigger(new TaskTrigger.Once(NOW.minusSeconds(5)))
        .status(TaskStatus.RUNNING)
        .nextRun(NOW.minusSeconds(5))
        .parameters(Map.of("p", 1))
        .build();
  }

  private static ScheduledTask cron(Instant nextRun, Misfire misfire) {
    return ScheduledTask.builder()
        .id("8")
        .type("fake")
        .name("Cron")
        .trigger(EVERY_TEN_MINUTES)
        .misfire(misfire)
        .status(TaskStatus.RUNNING)
        .nextRun(nextRun)
        .build();
  }

  @Test
  void aDueOneTimeTaskRunsAndIsDone() {
    this.claim(once());

    ExecuteDueTasks.Result result = this.execute.execute(DIRECT);

    assertThat(result).as("one task started").isEqualTo(new ExecuteDueTasks.Result(1, 0));
    assertThat(this.type.contexts)
        .as("the type should get the task")
        .extracting(
            TaskRunContext::taskId,
            TaskRunContext::taskName,
            TaskRunContext::parameters,
            TaskRunContext::cause,
            TaskRunContext::scheduledFor)
        .containsExactly(
            org.assertj.core.groups.Tuple.tuple(
                "7", "Once", Map.of("p", 1), RunCause.SCHEDULE, NOW.minusSeconds(5)));
    verify(this.repository).finishOnce("7", TaskResultStatus.DONE, NOW, null);
    assertThat(this.history.recent(10))
        .as("the run should be noted as done")
        .extracting(TaskRun::state)
        .containsExactly(RunState.DONE);
    assertThat(this.execute.running()).as("nothing runs any more").isZero();
  }

  @Test
  void aFailingOneTimeTaskIsFailed() {
    this.claim(once());
    this.type.failure = new IllegalStateException("no channel");

    this.execute.execute(DIRECT);

    verify(this.repository).finishOnce("7", TaskResultStatus.FAILED, NOW, "no channel");
    assertThat(this.history.recent(10))
        .as("the run should be noted as failed")
        .extracting(TaskRun::state, TaskRun::error)
        .containsExactly(org.assertj.core.groups.Tuple.tuple(RunState.FAILED, "no channel"));
  }

  @Test
  void aFailureWithoutMessageKeepsTheExceptionName() {
    this.claim(once());
    this.type.failure = new IllegalStateException();

    this.execute.execute(DIRECT);

    verify(this.repository)
        .finishOnce("7", TaskResultStatus.FAILED, NOW, IllegalStateException.class.getName());
  }

  @Test
  void aFailedResultIsKeptWithAShortenedError() {
    this.claim(once());
    this.type.result = TaskResult.failed("x".repeat(2000));

    this.execute.execute(DIRECT);

    verify(this.repository).finishOnce("7", TaskResultStatus.FAILED, NOW, "x".repeat(1024));
  }

  @Test
  void anInterruptedRunKeepsTheInterrupt() {
    this.claim(once());
    this.type.failure = new InterruptedException("stop");

    this.execute.execute(DIRECT);

    assertThat(Thread.interrupted()).as("the interrupt should be kept").isTrue();
    verify(this.repository).finishOnce("7", TaskResultStatus.FAILED, NOW, "stop");
  }

  @Test
  void aTaskOfAnUnknownTypeFails() {
    this.claim(once().toBuilder().type("gone").build());

    this.execute.execute(DIRECT);

    verify(this.repository).finishOnce("7", TaskResultStatus.FAILED, NOW, "unknown task type gone");
  }

  @Test
  void aRecurringTaskWaitsForItsNextRun() {
    this.claim(cron(NOW.minusSeconds(5), Misfire.SKIP));

    this.execute.execute(DIRECT);

    verify(this.repository).reschedule("8", NEXT, TaskResultStatus.DONE, NOW, null);
    assertThat(this.history.skipped).as("nothing skipped").isEmpty();
  }

  @Test
  void aRunLongerThanTheIntervalNotesTheSkippedPointInTime() {
    this.claim(cron(NOW.minusSeconds(5), Misfire.SKIP));
    this.type.duration = Duration.ofMinutes(15);

    this.execute.execute(DIRECT);

    Instant end = NOW.plus(Duration.ofMinutes(15));
    assertThat(this.history.skipped)
        .as("the point in time during the run should be noted")
        .containsExactly("the previous run was still busy");
    verify(this.repository).reschedule("8", NEXT, TaskResultStatus.DONE, end, null);
  }

  @Test
  void aMissedRecurringTaskIsSkipped() {
    this.claim(cron(NOW.minus(Duration.ofHours(3)), Misfire.SKIP));

    this.execute.execute(DIRECT);

    assertThat(this.type.contexts).as("the task should not run").isEmpty();
    assertThat(this.history.skipped).as("the miss should be noted").hasSize(1);
    verify(this.repository).reschedule("8", NEXT, TaskResultStatus.SKIPPED, NOW, null);
  }

  @Test
  void aMissedRecurringTaskRunsOnceToCatchUp() {
    this.claim(cron(NOW.minus(Duration.ofHours(3)), Misfire.RUN_ONCE));

    this.execute.execute(DIRECT);

    assertThat(this.type.contexts)
        .as("the task should run once to catch up")
        .extracting(TaskRunContext::cause)
        .containsExactly(RunCause.CATCH_UP);
    verify(this.repository).reschedule("8", NEXT, TaskResultStatus.DONE, NOW, null);
  }

  @Test
  void aLateOneTimeTaskRunsAnyway() {
    this.claim(once().toBuilder().nextRun(NOW.minus(Duration.ofDays(1))).build());

    this.execute.execute(DIRECT);

    assertThat(this.type.contexts).as("a one-time task should always run").hasSize(1);
  }

  @Test
  void anInvalidCronExpressionLeavesNoNextRun() {
    this.claim(cron(NOW.minusSeconds(5), Misfire.SKIP));
    when(this.nextRunCalculator.next(eq(EVERY_TEN_MINUTES), any()))
        .thenThrow(new IllegalArgumentException("invalid"));

    this.execute.execute(DIRECT);

    verify(this.repository).reschedule("8", null, TaskResultStatus.DONE, NOW, null);
  }

  @Test
  void runningClaimsGetAHeartbeatAndOthersAreReleased() {
    List<Runnable> waiting = new ArrayList<>();
    this.claim(once());
    this.execute.execute(waiting::add);
    when(this.repository.claimDue(eq(NOW), anyString(), anyInt())).thenReturn(0);

    this.execute.execute(DIRECT);

    verify(this.repository).heartbeat(any(), eq(NOW));
    verify(this.repository, times(2)).releaseStaleClaims(NOW.minus(Duration.ofMinutes(5)));
    assertThat(this.execute.running()).as("the first task still runs").isOne();

    waiting.forEach(Runnable::run);

    assertThat(this.execute.running()).as("the task has ended").isZero();
  }

  @Test
  void noHeartbeatWithoutRunningTasks() {
    when(this.repository.claimDue(eq(NOW), anyString(), anyInt())).thenReturn(0);

    this.execute.execute(DIRECT);

    verify(this.repository, never()).heartbeat(any(), any());
    verify(this.repository, never()).getClaimed(anyString());
  }

  @Test
  void aFullBatchIsFollowedByTheNextOne() {
    when(this.repository.claimDue(eq(NOW), anyString(), anyInt()))
        .thenReturn(ExecuteDueTasks.BATCH, 0);
    when(this.repository.getClaimed(anyString())).thenReturn(List.of());

    this.execute.execute(DIRECT);

    verify(this.repository, times(2)).claimDue(eq(NOW), anyString(), anyInt());
  }

  @Test
  void aRejectedRunReleasesItsClaim() {
    this.claim(once());

    ExecuteDueTasks.Result result =
        this.execute.execute(
            r -> {
              throw new IllegalStateException("full");
            });

    assertThat(result.started()).as("nothing started").isZero();
    assertThat(this.execute.running()).as("the claim is not held").isZero();
  }

  @Test
  void aFailureWhileEndingIsLogged() {
    this.claim(once());
    doThrow(new IllegalStateException("db down"))
        .when(this.repository)
        .finishOnce(anyString(), any(), any(), isNull());

    this.execute.execute(DIRECT);

    assertThat(this.execute.running()).as("the claim is not held").isZero();
  }

  /** A type that records its runs. */
  private final class FakeType implements ScheduledTaskType {

    private final List<TaskRunContext> contexts = new ArrayList<>();
    private @Nullable Exception failure;
    private TaskResult result = TaskResult.done(Map.of());
    private Duration duration = Duration.ZERO;

    @Override
    public String id() {
      return "fake";
    }

    @Override
    public TaskResult run(TaskRunContext context) throws Exception {
      this.contexts.add(context);
      ExecuteDueTasksTest.this.clock.advance(this.duration);
      if (this.failure != null) {
        throw this.failure;
      }
      return this.result;
    }
  }

  /** A history that keeps everything. */
  private static final class RecordingHistory implements TaskRunHistory {

    private final List<TaskRun> runs = new ArrayList<>();
    private final List<String> skipped = new ArrayList<>();

    @Override
    public TaskRun started(ScheduledTask task, RunCause cause, Instant at) {
      return new TaskRun(
          UUID.randomUUID().toString(),
          task.id().orElseThrow(),
          task.type(),
          task.name(),
          cause,
          at,
          null,
          RunState.RUNNING,
          Map.of(),
          null);
    }

    @Override
    public void finished(TaskRun run, TaskResult result, Instant at) {
      this.runs.add(
          new TaskRun(
              run.runId(),
              run.taskId(),
              run.type(),
              run.name(),
              run.cause(),
              run.startedAt(),
              at,
              result.status() == TaskResult.Status.DONE ? RunState.DONE : RunState.FAILED,
              result.summary(),
              result.error()));
    }

    @Override
    public void skipped(ScheduledTask task, String reason, Instant at) {
      this.skipped.add(reason.startsWith("missed") ? "missed" : reason);
    }

    @Override
    public List<TaskRun> recent(int limit) {
      return List.copyOf(this.runs);
    }

    @Override
    public List<TaskRun> running() {
      return List.of();
    }
  }

  /** A clock that the test moves on. */
  private static final class MutableClock extends Clock {

    private Instant now;

    MutableClock(Instant now) {
      this.now = now;
    }

    void advance(Duration duration) {
      this.now = this.now.plus(duration);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return this.now;
    }
  }
}
