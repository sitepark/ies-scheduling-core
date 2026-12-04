package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.RegisteredTaskType;
import com.sitepark.ies.scheduling.core.domain.value.ScheduledTaskFilter;
import com.sitepark.ies.scheduling.core.domain.value.ScheduledTaskPage;
import com.sitepark.ies.scheduling.core.domain.value.ScheduledTaskQuery;
import com.sitepark.ies.scheduling.core.domain.value.ScheduledTaskSort;
import com.sitepark.ies.scheduling.core.domain.value.TaskOrigin;
import com.sitepark.ies.scheduling.core.domain.value.TaskRunQuery;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.scheduling.core.port.SchedulingSettingsStore;
import com.sitepark.ies.scheduling.core.port.TaskRunHistory;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"PMD.UnitTestContainsTooManyAsserts", "PMD.TooManyMethods"})
class ReadUseCasesTest {

  private ScheduledTaskRepository repository;
  private TaskRunHistory history;
  private SchedulingSettingsStore settings;
  private AccessControl access;
  private AccessControl denied;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.history = mock();
    this.settings = mock();
    this.access = Fixtures.allowAll();
    this.denied = Fixtures.denyAll();
  }

  @Test
  void aPageHasTheTasksAndTheTotal() {
    ScheduledTask task = Fixtures.task("7", "import", CRON).build();
    ScheduledTaskQuery query =
        new ScheduledTaskQuery(
            new ScheduledTaskFilter.Enabled(true), ScheduledTaskSort.NAME, false, 10, 5);
    when(this.repository.find(query)).thenReturn(List.of(task));
    when(this.repository.count(query.filter())).thenReturn(42L);

    ScheduledTaskPage page = new GetScheduledTasks(this.repository, this.access).execute(query);

    assertThat(page.items()).as("items").containsExactly(task);
    assertThat(page.total()).as("total").isEqualTo(42L);
    assertThat(page.offset()).as("offset").isEqualTo(10);
    assertThat(page.limit()).as("limit").isEqualTo(5);
  }

  @Test
  void aPageNeedsTheRightToView() {
    GetScheduledTasks get = new GetScheduledTasks(this.repository, this.denied);
    ScheduledTaskQuery query = ScheduledTaskQuery.firstPage();

    assertThatThrownBy(() -> get.execute(query)).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void aQueryRejectsAnOutOfRangeLimit() {
    assertThatThrownBy(() -> new ScheduledTaskQuery(null, ScheduledTaskSort.ID, true, 0, 0))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new ScheduledTaskQuery(null, ScheduledTaskSort.ID, true, -1, 5))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void aTaskIsReadByIdAndByKey() {
    ScheduledTask task = Fixtures.task("7", "import", CRON).key("k").build();
    when(this.repository.get("7")).thenReturn(Optional.of(task));
    when(this.repository.getByKey("k")).thenReturn(Optional.of(task));
    GetScheduledTask get = new GetScheduledTask(this.repository, this.access);

    assertThat(get.byId("7")).as("by id").isEqualTo(task);
    assertThat(get.byKey("k")).as("by key").isEqualTo(task);
  }

  @Test
  void anUnknownTaskIsNotFound() {
    GetScheduledTask get = new GetScheduledTask(this.repository, this.access);

    assertThatThrownBy(() -> get.byId("7")).isInstanceOf(TaskNotFoundException.class);
    assertThatThrownBy(() -> get.byKey("k")).isInstanceOf(TaskNotFoundException.class);
  }

  @Test
  void aTaskNeedsTheRightToView() {
    GetScheduledTask get = new GetScheduledTask(this.repository, this.denied);

    assertThatThrownBy(() -> get.byId("7")).isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> get.byKey("k")).isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void theTypesAreListedByTheirIdsWithTheirOrigin() {
    TaskTypeRegistry types = new TaskTypeRegistry(Set.of(Fixtures.type("b")));
    types.register(Fixtures.type("a"), TaskOrigin.EXTENSION);

    assertThat(new GetTaskTypes(types, this.access).execute())
        .as("ids and origins")
        .extracting(RegisteredTaskType::id, RegisteredTaskType::origin)
        .containsExactly(tuple("a", TaskOrigin.EXTENSION), tuple("b", TaskOrigin.SYSTEM));
    assertThatThrownBy(() -> new GetTaskTypes(types, this.denied).execute())
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void theRunsComeFromTheHistory() {
    TaskRunQuery query = TaskRunQuery.latest(10);
    TaskRun run = mock();
    when(this.history.find(query)).thenReturn(List.of(run));

    assertThat(new GetTaskRuns(this.history, this.access).execute(query))
        .as("runs")
        .containsExactly(run);
    assertThatThrownBy(() -> new GetTaskRuns(this.history, this.denied).execute(query))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void theRetentionDefaultsTo200() {
    when(this.settings.taskRunRetention()).thenReturn(Optional.empty());

    assertThat(new GetTaskRunRetention(this.settings, this.access).execute())
        .as("default")
        .isEqualTo(200);
  }

  @Test
  void theRetentionIsReadFromTheSettings() {
    when(this.settings.taskRunRetention()).thenReturn(Optional.of(50));

    assertThat(new GetTaskRunRetention(this.settings, this.access).execute())
        .as("stored")
        .isEqualTo(50);
    assertThatThrownBy(() -> new GetTaskRunRetention(this.settings, this.denied).execute())
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void theRetentionIsStoredAndAppliedToTheHistory() {
    new SetTaskRunRetention(this.settings, this.history, this.access).execute(500);

    verify(this.settings).setTaskRunRetention(500);
    verify(this.history).resize(500);
  }

  @Test
  void theRetentionMustBeInRange() {
    SetTaskRunRetention set = new SetTaskRunRetention(this.settings, this.history, this.access);

    assertThatThrownBy(() -> set.execute(0)).isInstanceOf(RuntimeException.class);
    assertThatThrownBy(() -> set.execute(10_001)).isInstanceOf(RuntimeException.class);
    assertThatThrownBy(
            () -> new SetTaskRunRetention(this.settings, this.history, this.denied).execute(5))
        .isInstanceOf(AccessDeniedException.class);
  }
}
