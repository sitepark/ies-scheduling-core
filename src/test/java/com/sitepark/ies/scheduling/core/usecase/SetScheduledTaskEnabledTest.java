package com.sitepark.ies.scheduling.core.usecase;

import static com.sitepark.ies.scheduling.core.usecase.Fixtures.CRON;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NEXT;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.NOW;
import static com.sitepark.ies.scheduling.core.usecase.Fixtures.ONCE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.EntryActionReadOnlyException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class SetScheduledTaskEnabledTest {

  private static final Instant OLD = Instant.parse("2026-12-01T00:00:00Z");

  private ScheduledTaskRepository repository;
  private AccessControl access;
  private SetScheduledTaskEnabled enable;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.access = Fixtures.allowAll();
    this.enable = this.newEnable();
  }

  private SetScheduledTaskEnabled newEnable() {
    TaskPreparer preparer =
        new TaskPreparer(
            Fixtures.calculator(), new TaskTypeRegistry(Set.of(Fixtures.type("import"))));
    return new SetScheduledTaskEnabled(
        this.repository, preparer, this.access, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  private ScheduledTask updated() {
    ArgumentCaptor<ScheduledTask> captor = forClass(ScheduledTask.class);
    verify(this.repository).update(captor.capture());
    return captor.getValue();
  }

  @Test
  void enablingARecurringTaskRecalculatesTheNextRunFromNow() {
    when(this.repository.get("7"))
        .thenReturn(
            Optional.of(Fixtures.task("7", "import", CRON).enabled(false).nextRun(OLD).build()));

    this.enable.execute("7", true);

    assertThat(this.updated().nextRun()).as("no missed run for the time it was off").contains(NEXT);
    assertThat(this.updated().enabled()).as("enabled").isTrue();
  }

  @Test
  void disablingKeepsTheNextRun() {
    when(this.repository.get("7"))
        .thenReturn(Optional.of(Fixtures.task("7", "import", CRON).nextRun(OLD).build()));

    this.enable.execute("7", false);

    assertThat(this.updated().nextRun()).as("next run").contains(OLD);
    assertThat(this.updated().enabled()).as("enabled").isFalse();
  }

  @Test
  void enablingAOneTimeTaskKeepsItsPointInTime() {
    when(this.repository.get("7"))
        .thenReturn(
            Optional.of(Fixtures.task("7", "import", ONCE).enabled(false).nextRun(OLD).build()));

    this.enable.execute("7", true);

    assertThat(this.updated().nextRun()).as("next run").contains(OLD);
  }

  @Test
  void anUnknownTaskIsNotFound() {
    assertThatThrownBy(() -> this.enable.execute("7", true))
        .isInstanceOf(TaskNotFoundException.class);
  }

  @Test
  void anEntryActionIsRefused() {
    when(this.repository.get("7"))
        .thenReturn(Optional.of(Fixtures.task("7", EntryActionTaskType.ID, ONCE).build()));

    assertThatThrownBy(() -> this.enable.execute("7", false))
        .isInstanceOf(EntryActionReadOnlyException.class);
  }

  @Test
  void withoutRightItIsDenied() {
    this.access = Fixtures.denyAll();
    SetScheduledTaskEnabled denied = this.newEnable();

    assertThatThrownBy(() -> denied.execute("7", true)).isInstanceOf(AccessDeniedException.class);
  }
}
