package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.ONCE;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.domain.exception.EntryActionReadOnlyException;
import com.sitepark.ies.scheduling.core.domain.exception.SystemTaskNotRemovableException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskAlreadyRunningException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class RemoveScheduledTaskTest {

  private ScheduledTaskRepository repository;
  private AccessControl access;
  private RemoveScheduledTask remove;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.access = Fixtures.allowAll();
    this.remove = this.newRemove();
  }

  private RemoveScheduledTask newRemove() {
    TaskPreparer preparer = new TaskPreparer(Fixtures.calculator(), new TaskTypeRegistry(Set.of()));
    return new RemoveScheduledTask(this.repository, preparer, this.access);
  }

  @Test
  void aTaskIsRemoved() {
    when(this.repository.get("7"))
        .thenReturn(Optional.of(Fixtures.task("7", "import", CRON).build()));

    this.remove.execute("7");

    verify(this.repository).remove("7");
  }

  @Test
  void aTaskOfTheSystemIsNotRemovable() {
    when(this.repository.get("7"))
        .thenReturn(Optional.of(Fixtures.task("7", "import", CRON).key("system.x").build()));

    assertThatThrownBy(() -> this.remove.execute("7"))
        .isInstanceOf(SystemTaskNotRemovableException.class);
    verify(this.repository, never()).remove(anyString());
  }

  @Test
  void aRunningTaskIsNotRemovable() {
    when(this.repository.get("7"))
        .thenReturn(
            Optional.of(Fixtures.task("7", "import", CRON).status(TaskStatus.RUNNING).build()));

    assertThatThrownBy(() -> this.remove.execute("7"))
        .isInstanceOf(TaskAlreadyRunningException.class);
  }

  @Test
  void anEntryActionIsRefused() {
    when(this.repository.get("7"))
        .thenReturn(Optional.of(Fixtures.task("7", EntryActionTaskType.ID, ONCE).build()));

    assertThatThrownBy(() -> this.remove.execute("7"))
        .isInstanceOf(EntryActionReadOnlyException.class);
  }

  @Test
  void anUnknownTaskIsNotFound() {
    assertThatThrownBy(() -> this.remove.execute("7")).isInstanceOf(TaskNotFoundException.class);
  }

  @Test
  void withoutRightItIsDenied() {
    this.access = Fixtures.denyAll();
    RemoveScheduledTask denied = this.newRemove();

    assertThatThrownBy(() -> denied.execute("7")).isInstanceOf(AccessDeniedException.class);
  }
}
