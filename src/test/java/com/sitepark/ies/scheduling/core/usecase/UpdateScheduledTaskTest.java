package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.LATER;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NEXT;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NOW;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.ONCE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.api.TaskParameter;
import com.sitepark.ies.scheduling.core.api.TaskParameterType;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.EntryActionReadOnlyException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.Misfire;
import com.sitepark.ies.scheduling.core.domain.value.NotificationTarget;
import com.sitepark.ies.scheduling.core.domain.value.NotifyOn;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings({"PMD.UnitTestContainsTooManyAsserts", "PMD.ExcessiveImports"})
class UpdateScheduledTaskTest {

  private static final Instant OLD = Instant.parse("2026-12-01T00:00:00Z");

  private ScheduledTaskRepository repository;
  private AccessControl access;
  private UpdateScheduledTask update;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.access = Fixtures.allowAll();
    this.update = this.newUpdate();
  }

  private UpdateScheduledTask newUpdate() {
    TaskPreparer preparer =
        new TaskPreparer(
            Fixtures.calculator(),
            new TaskTypeRegistry(
                Set.of(
                    Fixtures.type(
                        "import",
                        List.of(TaskParameter.optional("a", TaskParameterType.STRING, "A")),
                        true,
                        null))));
    return new UpdateScheduledTask(
        this.repository, preparer, this.access, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private ScheduledTask stored(ScheduledTask task) {
    when(this.repository.get("7")).thenReturn(Optional.of(task));
    return task;
  }

  private ScheduledTask updated() {
    ArgumentCaptor<ScheduledTask> captor = forClass(ScheduledTask.class);
    verify(this.repository).update(captor.capture());
    return captor.getValue();
  }

  @Test
  void aChangedTriggerRecalculatesTheNextRun() {
    this.stored(Fixtures.task("7", "import", ONCE).nextRun(OLD).createdBy("3").key("k").build());
    ScheduledTask changes =
        Fixtures.task("x", "other", CRON)
            .name("renamed")
            .misfire(Misfire.RUN_ONCE)
            .parameters(Map.of("a", "b"))
            .enabled(false)
            .build();

    this.update.execute("7", changes);

    ScheduledTask task = this.updated();
    assertThat(task.nextRun()).as("next run").contains(NEXT);
    assertThat(task.name()).as("name").isEqualTo("renamed");
    assertThat(task.misfire()).as("misfire").isEqualTo(Misfire.RUN_ONCE);
    assertThat(task.enabled()).as("enabled").isFalse();
    assertThat(task.type()).as("type stays").isEqualTo("import");
    assertThat(task.key()).as("key stays").contains("k");
    assertThat(task.createdBy()).as("creator stays").contains("3");
  }

  @Test
  void aFinishedOneTimeTaskWaitsAgainWithANewPointInTime() {
    this.stored(
        Fixtures.task("7", "import", new TaskTrigger.Once(OLD))
            .status(TaskStatus.DONE)
            .lastResult(TaskResultStatus.DONE)
            .build());

    this.update.execute("7", Fixtures.task("7", "import", ONCE).build());

    ScheduledTask task = this.updated();
    assertThat(task.status()).as("pending").isEqualTo(TaskStatus.PENDING);
    assertThat(task.nextRun()).as("next run").contains(LATER);
  }

  @Test
  void anUnchangedTriggerKeepsTheNextRun() {
    this.stored(Fixtures.task("7", "import", CRON).nextRun(OLD).build());

    this.update.execute("7", Fixtures.task("7", "import", CRON).name("renamed").build());

    assertThat(this.updated().nextRun()).as("next run").contains(OLD);
  }

  @Test
  void aRunningTaskKeepsRunning() {
    this.stored(Fixtures.task("7", "import", ONCE).status(TaskStatus.RUNNING).build());

    this.update.execute("7", Fixtures.task("7", "import", CRON).build());

    assertThat(this.updated().status()).as("status").isEqualTo(TaskStatus.RUNNING);
  }

  @Test
  void anUnknownTaskIsNotFound() {
    ScheduledTask changes = Fixtures.task("7", "import", CRON).build();

    assertThatThrownBy(() -> this.update.execute("7", changes))
        .isInstanceOf(TaskNotFoundException.class);
  }

  @Test
  void anEntryActionIsRefused() {
    this.stored(Fixtures.task("7", EntryActionTaskType.ID, ONCE).build());
    ScheduledTask changes = Fixtures.task("7", "import", CRON).build();

    assertThatThrownBy(() -> this.update.execute("7", changes))
        .isInstanceOf(EntryActionReadOnlyException.class);
    verify(this.repository, never()).update(any());
  }

  @Test
  void withoutRightItIsDenied() {
    this.access = Fixtures.denyAll();
    UpdateScheduledTask denied = this.newUpdate();
    ScheduledTask changes = Fixtures.task("7", "import", CRON).build();

    assertThatThrownBy(() -> denied.execute("7", changes))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void theNotificationIsReplacedAndChecked() {
    this.stored(Fixtures.task("7", "import", CRON).build());
    TaskNotification notification =
        new TaskNotification(NotifyOn.ALWAYS, List.of(NotificationTarget.email("ops@example.org")));

    this.update.execute("7", Fixtures.task("7", "import", CRON).notification(notification).build());
    assertThat(this.updated().notification()).as("set").contains(notification);

    ScheduledTask invalid =
        Fixtures.task("7", "import", CRON)
            .notification(new TaskNotification(NotifyOn.ALWAYS, List.of()))
            .build();
    assertThatThrownBy(() -> this.update.execute("7", invalid))
        .isInstanceOf(InvalidTaskException.class);
  }

  @Test
  void aChangeWithoutNotificationRemovesIt() {
    this.stored(
        Fixtures.task("7", "import", CRON)
            .notification(
                new TaskNotification(
                    NotifyOn.ALWAYS, List.of(NotificationTarget.email("ops@example.org"))))
            .build());

    this.update.execute("7", Fixtures.task("7", "import", CRON).build());

    assertThat(this.updated().notification()).isEmpty();
  }
}
