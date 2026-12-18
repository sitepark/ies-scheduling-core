package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NEXT;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskParameter;
import com.sitepark.ies.scheduling.core.api.TaskParameterType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.value.NotificationTarget;
import com.sitepark.ies.scheduling.core.domain.value.NotifyOn;
import com.sitepark.ies.scheduling.core.domain.value.RegisteredTaskType;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import com.sitepark.ies.scheduling.core.domain.value.TaskOrigin;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings({
  "PMD.UnitTestContainsTooManyAsserts",
  "PMD.LawOfDemeter",
  "PMD.ExcessiveImports"
})
class EnsureDefaultTaskTest {

  private static final ScheduledTaskType CLEANUP =
      Fixtures.type(
          "system.cleanup",
          List.of(TaskParameter.withDefault("months", TaskParameterType.INT, 120, "Months")),
          true,
          CRON);

  private ScheduledTaskRepository repository;
  private EnsureDefaultTask ensure;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    when(this.repository.create(any())).thenReturn("9");
    TaskPreparer preparer =
        new TaskPreparer(Fixtures.calculator(), new TaskTypeRegistry(Set.of(CLEANUP)));
    this.ensure =
        new EnsureDefaultTask(this.repository, preparer, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void theTaskOfTheSystemIsCreatedEnabledWithTheTypeIdAsKey() {
    Optional<String> id = this.ensure.execute(new RegisteredTaskType(CLEANUP, TaskOrigin.SYSTEM));

    ArgumentCaptor<ScheduledTask> stored = forClass(ScheduledTask.class);
    verify(this.repository).create(stored.capture());
    ScheduledTask task = stored.getValue();
    assertThat(id).as("id").contains("9");
    assertThat(task.key()).as("key").contains("system.cleanup");
    assertThat(task.name()).as("name").isEqualTo("type system.cleanup");
    assertThat(task.trigger()).as("schedule").isEqualTo(CRON);
    assertThat(task.enabled()).as("enabled").isTrue();
    assertThat(task.status()).as("pending").isEqualTo(TaskStatus.PENDING);
    assertThat(task.nextRun()).as("next run").contains(NEXT);
    assertThat(task.parameters()).as("defaults").isEqualTo(Map.of("months", 120));
  }

  @Test
  void theTaskOfAnExtensionIsCreatedDisabled() {
    this.ensure.execute(new RegisteredTaskType(CLEANUP, TaskOrigin.EXTENSION));

    ArgumentCaptor<ScheduledTask> stored = forClass(ScheduledTask.class);
    verify(this.repository).create(stored.capture());
    assertThat(stored.getValue().enabled()).as("disabled").isFalse();
  }

  @Test
  void theTaskOfAModuleIsCreatedEnabledOnRequest() {
    this.ensure.execute(new RegisteredTaskType(CLEANUP, TaskOrigin.MODULE), true);

    ArgumentCaptor<ScheduledTask> stored = forClass(ScheduledTask.class);
    verify(this.repository).create(stored.capture());
    assertThat(stored.getValue().enabled()).as("enabled").isTrue();
  }

  @Test
  void anExistingTaskStays() {
    when(this.repository.getByKey("system.cleanup"))
        .thenReturn(Optional.of(Fixtures.task("1", "system.cleanup", CRON).build()));

    assertThat(this.ensure.execute(new RegisteredTaskType(CLEANUP, TaskOrigin.SYSTEM)))
        .as("none created")
        .isEmpty();
    verify(this.repository, never()).create(any());
  }

  @Test
  void aSingletonWithATaskByHandGetsNoSecond() {
    when(this.repository.getByType("system.cleanup"))
        .thenReturn(List.of(Fixtures.task("1", "system.cleanup", CRON).build()));

    assertThat(this.ensure.execute(new RegisteredTaskType(CLEANUP, TaskOrigin.SYSTEM)))
        .as("none created")
        .isEmpty();
  }

  @Test
  void aTypeWithoutDefaultScheduleGetsNoTask() {
    assertThat(
            this.ensure.execute(
                new RegisteredTaskType(Fixtures.type("import"), TaskOrigin.EXTENSION)))
        .as("none created")
        .isEmpty();
    verify(this.repository, never()).create(any());
  }

  @Test
  void theTaskGetsTheDefaultNotificationOfItsType() {
    TaskNotification notification =
        new TaskNotification(
            NotifyOn.PROBLEMS, List.of(NotificationTarget.email("ops@example.org")));
    ScheduledTaskType notifying =
        new ScheduledTaskType() {
          @Override
          public String id() {
            return "system.cleanup";
          }

          @Override
          public Optional<TaskTrigger.Cron> defaultSchedule() {
            return Optional.of(CRON);
          }

          @Override
          public Optional<TaskNotification> defaultNotification() {
            return Optional.of(notification);
          }

          @Override
          public TaskResult run(TaskRunContext context) {
            return TaskResult.done(Map.of());
          }
        };
    EnsureDefaultTask ensureNotifying =
        new EnsureDefaultTask(
            this.repository,
            new TaskPreparer(Fixtures.calculator(), new TaskTypeRegistry(Set.of(notifying))),
            Clock.fixed(NOW, ZoneOffset.UTC));

    ensureNotifying.execute(new RegisteredTaskType(notifying, TaskOrigin.SYSTEM));

    ArgumentCaptor<ScheduledTask> stored = forClass(ScheduledTask.class);
    verify(this.repository).create(stored.capture());
    assertThat(stored.getValue().notification()).contains(notification);
  }
}
