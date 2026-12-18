package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NEXT;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskOutcome;
import com.sitepark.ies.scheduling.core.api.TaskReport;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.value.NotificationTarget;
import com.sitepark.ies.scheduling.core.domain.value.NotifyOn;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotice;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.scheduling.core.port.TaskNotifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"PMD.UnitTestContainsTooManyAsserts", "PMD.ExcessiveImports"})
class TaskNotificationTest {

  private ScheduledTaskRepository repository;
  private MutableClock clock;
  private final List<TaskNotice> notices = new ArrayList<>();
  private TaskNotifier notifier = this.notices::add;
  private TaskResult result = TaskResult.done(Map.of());
  private String messageType = ScheduledTaskType.DEFAULT_NOTIFICATION_MESSAGE_TYPE;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.clock = new MutableClock(NOW);
  }

  private void run(@Nullable NotifyOn notifyOn) {
    ScheduledTask task =
        Fixtures.task("7", "reporting", CRON)
            .nextRun(NOW)
            .notification(
                notifyOn == null
                    ? null
                    : new TaskNotification(
                        notifyOn, List.of(NotificationTarget.email("ops@example.org"))))
            .build();
    when(this.repository.get("7")).thenReturn(Optional.of(task));
    new TaskRunner(
            this.repository,
            new TaskTypeRegistry(Set.of(new ReportingType())),
            Fixtures.calculator(),
            new RecordingHistory(),
            new RecordingBackground(),
            this.notifier,
            this.clock)
        .runScheduled(task);
  }

  @Test
  void aTaskWithoutNotificationNotifiesNobody() {
    this.result = TaskResult.failed("broken");
    this.run(null);
    assertThat(this.notices).isEmpty();
  }

  @Test
  void problemsAreNotifiedAlways() {
    this.result = TaskResult.failed("broken");
    this.run(NotifyOn.PROBLEMS);

    assertThat(this.notices).hasSize(1);
    TaskNotice notice = this.notices.get(0);
    assertThat(notice.outcome()).as("outcome").isEqualTo(TaskOutcome.PROBLEMS);
    assertThat(notice.task().id()).as("task").contains("7");
    assertThat(notice.messageType())
        .as("default message type")
        .isEqualTo(ScheduledTaskType.DEFAULT_NOTIFICATION_MESSAGE_TYPE);
    assertThat(notice.finishedAt()).as("end").isEqualTo(NOW);
  }

  @Test
  void aRunWithoutReportThatIsDoneIsOkAndOnlyNotifiedForAlways() {
    this.run(NotifyOn.WARNINGS);
    assertThat(this.notices).as("warnings").isEmpty();

    this.run(NotifyOn.ALWAYS);
    assertThat(this.notices).as("always").hasSize(1);
    assertThat(this.notices.get(0).outcome()).isEqualTo(TaskOutcome.OK);
  }

  @Test
  void warningsOfTheReportAreNotifiedForWarningsButNotForProblems() {
    this.result =
        TaskResult.done(Map.of())
            .withReport(new TaskReport(TaskOutcome.WARNINGS, "3 skipped", Map.of(), null));

    this.run(NotifyOn.PROBLEMS);
    assertThat(this.notices).as("problems only").isEmpty();

    this.run(NotifyOn.WARNINGS);
    assertThat(this.notices).as("warnings").hasSize(1);
    assertThat(this.notices.get(0).reportIfAny().flatMap(TaskReport::summaryIfAny))
        .contains("3 skipped");
  }

  @Test
  void aCanceledRunIsOnlyNotifiedForAlways() {
    this.result = TaskResult.canceled(Map.of());

    this.run(NotifyOn.WARNINGS);
    assertThat(this.notices).as("warnings").isEmpty();

    this.run(NotifyOn.ALWAYS);
    assertThat(this.notices).as("always").hasSize(1);
    assertThat(this.notices.get(0).outcome()).as("no outcome").isNull();
  }

  @Test
  void theTypeNamesTheMessageType() {
    this.messageType = "transfer-run-report";
    this.run(NotifyOn.ALWAYS);
    assertThat(this.notices.get(0).messageType()).isEqualTo("transfer-run-report");
  }

  @Test
  void aFailingNotifierDoesNotChangeTheEndOfTheRun() {
    TaskNotifier failing = mock();
    doThrow(new IllegalStateException("smtp down")).when(failing).notify(any());
    this.notifier = failing;
    this.run(NotifyOn.ALWAYS);
    verify(this.repository).reschedule("7", NEXT, TaskResultStatus.DONE, NOW, null);
  }

  /** A type that returns the result of the test and names the message type of the test. */
  private final class ReportingType implements ScheduledTaskType {

    @Override
    public String id() {
      return "reporting";
    }

    @Override
    public String notificationMessageType() {
      return TaskNotificationTest.this.messageType;
    }

    @Override
    public TaskResult run(TaskRunContext context) {
      return TaskNotificationTest.this.result;
    }
  }
}
