package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.domain.value.ActionKind;
import com.sitepark.ies.scheduling.core.domain.value.ActionStatus;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.OptionalLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class ReplaceScheduledActionsTest {

  private static final String ENTRY = "100560100000019673";
  private static final Instant NOW = Instant.parse("2026-11-10T10:00:00Z");

  private ScheduledActionRepository repository;
  private ReplaceScheduledActions replace;

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.replace = new ReplaceScheduledActions(this.repository, Clock.fixed(NOW, ZoneOffset.UTC));
    when(this.repository.lockSourceVersion(ENTRY)).thenReturn(OptionalLong.empty());
  }

  private static ScheduledAction at(Instant due) {
    return ScheduledAction.builder()
        .entryId(ENTRY)
        .kind(ActionKind.DEPUBLISH)
        .dueAt(due)
        .channels(List.of("55"))
        .build();
  }

  @SuppressWarnings("unchecked")
  private List<ScheduledAction> created() {
    ArgumentCaptor<List<ScheduledAction>> captor = ArgumentCaptor.forClass(List.class);
    verify(this.repository).create(captor.capture());
    return captor.getValue();
  }

  @Test
  void aFutureActionWaits() {
    this.replace.execute(
        new ReplaceScheduledActions.Request(
            ENTRY, OptionalLong.of(1L), List.of(at(NOW.plusSeconds(60)))));

    assertThat(this.created())
        .as("an action in the future should wait")
        .extracting(ScheduledAction::status)
        .containsExactly(ActionStatus.PENDING);
  }

  @Test
  void aPastActionIsDone() {
    this.replace.execute(
        new ReplaceScheduledActions.Request(
            ENTRY, OptionalLong.of(1L), List.of(at(NOW.minusSeconds(60)))));

    assertThat(this.created())
        .as("an action whose time has passed should be done, as the former world never ran it")
        .extracting(ScheduledAction::status)
        .containsExactly(ActionStatus.DONE);
  }

  @Test
  void aPastActionTheFormerSchedulerStillWaitsForWaits() {
    this.replace.execute(
        new ReplaceScheduledActions.Request(
            ENTRY, OptionalLong.of(1L), List.of(at(NOW.minusSeconds(60))), a -> true));

    assertThat(this.created())
        .as("an overdue action the former scheduler would still catch up should wait")
        .extracting(ScheduledAction::status)
        .containsExactly(ActionStatus.PENDING);
  }

  @Test
  void anUnchangedActionKeepsItsState() {
    ScheduledAction running =
        at(NOW.minusSeconds(60)).toBuilder().id("7").status(ActionStatus.RUNNING).build();
    when(this.repository.getByEntry(ENTRY)).thenReturn(List.of(running));

    ReplaceScheduledActions.Result result =
        this.replace.execute(
            new ReplaceScheduledActions.Request(
                ENTRY, OptionalLong.of(2L), List.of(at(NOW.minusSeconds(60)))));

    assertThat(result)
        .as("storing the same action again should keep it, with its state")
        .isEqualTo(new ReplaceScheduledActions.Result(true, 0, 0, 1));
    verify(this.repository, never()).create(anyList());
    verify(this.repository, never()).remove(anyList());
  }

  @Test
  void aChangedActionReplacesTheFormerOne() {
    when(this.repository.getByEntry(ENTRY))
        .thenReturn(List.of(at(NOW.plusSeconds(60)).toBuilder().id("7").build()));

    this.replace.execute(
        new ReplaceScheduledActions.Request(
            ENTRY, OptionalLong.of(2L), List.of(at(NOW.plusSeconds(120)))));

    verify(this.repository).remove(List.of("7"));
  }

  @Test
  void anOlderVersionIsNotStored() {
    when(this.repository.lockSourceVersion(ENTRY)).thenReturn(OptionalLong.of(5L));

    ReplaceScheduledActions.Result result =
        this.replace.execute(
            new ReplaceScheduledActions.Request(
                ENTRY, OptionalLong.of(4L), List.of(at(NOW.plusSeconds(60)))));

    assertThat(result.stored()).as("a newer stored version should win").isFalse();
    verify(this.repository, never()).create(anyList());
  }

  @Test
  void theSourceVersionIsStored() {
    this.replace.execute(
        new ReplaceScheduledActions.Request(ENTRY, OptionalLong.of(3L), List.of()));

    verify(this.repository).storeSourceVersion(ENTRY, 3L);
  }
}
