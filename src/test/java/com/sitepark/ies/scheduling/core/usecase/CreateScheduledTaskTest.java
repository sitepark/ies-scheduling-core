package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.LATER;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NEXT;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NOW;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.ONCE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.api.TaskParameter;
import com.sitepark.ies.scheduling.core.api.TaskParameterType;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.EntryActionReadOnlyException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException.ParameterError;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTriggerException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskTypeNotFoundException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskTypeSingletonException;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.CurrentUser;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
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
  "PMD.ExcessiveImports",
  "PMD.LawOfDemeter"
})
class CreateScheduledTaskTest {

  private ScheduledTaskRepository repository;
  private CurrentUser currentUser;
  private AccessControl access;
  private CreateScheduledTask create;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.currentUser = mock();
    this.access = Fixtures.allowAll();
    when(this.currentUser.userId()).thenReturn(Optional.of("5"));
    this.create = this.newCreate();
  }

  private CreateScheduledTask newCreate() {
    TaskPreparer preparer =
        new TaskPreparer(
            Fixtures.calculator(),
            new TaskTypeRegistry(
                Set.of(
                    Fixtures.type("import"),
                    Fixtures.type(
                        "export",
                        List.of(
                            TaskParameter.required("target", TaskParameterType.STRING, "Target"),
                            TaskParameter.withDefault(
                                "limit", TaskParameterType.INT, 100, "Limit")),
                        false,
                        null))));
    return new CreateScheduledTask(
        this.repository, preparer, this.access, this.currentUser, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void aRecurringTaskGetsItsNextRunAndTheCreator() {
    when(this.repository.create(org.mockito.ArgumentMatchers.any())).thenReturn("9");
    ScheduledTask task =
        Fixtures.task("ignored", "import", CRON)
            .status(TaskStatus.RUNNING)
            .lastResult(com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus.DONE)
            .build();

    String id = this.create.execute(task);

    ArgumentCaptor<ScheduledTask> stored = forClass(ScheduledTask.class);
    verify(this.repository).create(stored.capture());
    assertThat(id).as("id").isEqualTo("9");
    assertThat(stored.getValue().id()).as("no id").isEmpty();
    assertThat(stored.getValue().status()).as("pending").isEqualTo(TaskStatus.PENDING);
    assertThat(stored.getValue().nextRun()).as("next run").contains(NEXT);
    assertThat(stored.getValue().createdBy()).as("creator").contains("5");
    assertThat(stored.getValue().lastResult()).as("no result").isEmpty();
  }

  @Test
  void aOneTimeTaskIsDueAtItsPointInTime() {
    this.create.execute(Fixtures.task("1", "import", ONCE).build());

    ArgumentCaptor<ScheduledTask> stored = forClass(ScheduledTask.class);
    verify(this.repository).create(stored.capture());
    assertThat(stored.getValue().nextRun()).as("next run").contains(LATER);
  }

  @Test
  void withoutRightItIsDenied() {
    this.access = Fixtures.denyAll();
    CreateScheduledTask denied = this.newCreate();
    ScheduledTask task = Fixtures.task("1", "import", CRON).build();

    assertThatThrownBy(() -> denied.execute(task)).isInstanceOf(AccessDeniedException.class);
    verify(this.repository, never()).create(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void aKeyIsRefused() {
    ScheduledTask task = Fixtures.task("1", "import", CRON).key("system.x").build();

    assertThatThrownBy(() -> this.create.execute(task)).isInstanceOf(InvalidTaskException.class);
  }

  @Test
  void aBlankNameIsRefused() {
    ScheduledTask task = Fixtures.task("1", "import", CRON).name(" ").build();

    assertThatThrownBy(() -> this.create.execute(task)).isInstanceOf(InvalidTaskException.class);
  }

  @Test
  void anEntryActionIsRefused() {
    ScheduledTask task = Fixtures.task("1", EntryActionTaskType.ID, ONCE).build();

    assertThatThrownBy(() -> this.create.execute(task))
        .isInstanceOf(EntryActionReadOnlyException.class);
  }

  @Test
  void anUnknownTypeIsRefused() {
    ScheduledTask task = Fixtures.task("1", "gone", CRON).build();

    assertThatThrownBy(() -> this.create.execute(task))
        .isInstanceOf(TaskTypeNotFoundException.class);
  }

  @Test
  void anInvalidCronIsRefused() {
    ScheduledTask task =
        Fixtures.task("1", "import", new TaskTrigger.Cron(Fixtures.BAD, CRON.zone())).build();

    assertThatThrownBy(() -> this.create.execute(task)).isInstanceOf(InvalidTriggerException.class);
  }

  @Test
  void aSecondTaskOfASingletonTypeIsRefused() {
    when(this.repository.getByType("import"))
        .thenReturn(List.of(Fixtures.task("3", "import", CRON).build()));
    ScheduledTask task = Fixtures.task("1", "import", CRON).build();

    assertThatThrownBy(() -> this.create.execute(task))
        .isInstanceOf(TaskTypeSingletonException.class);
    verify(this.repository, never()).create(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void aTypeThatIsNoSingletonHasMoreTasks() {
    when(this.repository.getByType("export"))
        .thenReturn(List.of(Fixtures.task("3", "export", CRON).build()));
    ScheduledTask task =
        Fixtures.task("1", "export", CRON).parameters(Map.of("target", "a")).build();

    this.create.execute(task);

    verify(this.repository).create(org.mockito.ArgumentMatchers.any());
  }

  @Test
  void theParametersGetTheirDefaults() {
    this.create.execute(
        Fixtures.task("1", "export", CRON).parameters(Map.of("target", "a")).build());

    ArgumentCaptor<ScheduledTask> stored = forClass(ScheduledTask.class);
    verify(this.repository).create(stored.capture());
    assertThat(stored.getValue().parameters())
        .as("with default")
        .isEqualTo(Map.of("target", "a", "limit", 100));
  }

  @Test
  void invalidParametersAreRefusedPerParameter() {
    ScheduledTask task =
        Fixtures.task("1", "export", CRON).parameters(Map.of("limit", "x", "other", 1)).build();

    assertThatThrownBy(() -> this.create.execute(task))
        .isInstanceOfSatisfying(
            InvalidTaskParametersException.class,
            e ->
                assertThat(e.getErrors())
                    .as("errors")
                    .containsExactly(
                        new ParameterError("other", "unknown"),
                        new ParameterError("target", "required"),
                        new ParameterError("limit", "not a whole number")));
  }
}
