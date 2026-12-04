package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.domain.value.ActionKind;
import com.sitepark.ies.scheduling.core.domain.value.ActionStatus;
import com.sitepark.ies.scheduling.core.port.ExecutionHandover;
import com.sitepark.ies.scheduling.core.port.ScheduledActionExecutor;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class ExecuteDueActionsTest {

  private static final Instant NOW = Instant.parse("2026-11-10T10:00:00Z");

  private ScheduledActionRepository repository;
  private ScheduledActionExecutor executor;
  private ExecutionHandover handover;
  private ExecuteDueActions execute;
  private final ScheduledAction action =
      ScheduledAction.builder()
          .id("7")
          .entryId("100560100000019673")
          .kind(ActionKind.DEPUBLISH)
          .dueAt(NOW.minusSeconds(30))
          .status(ActionStatus.RUNNING)
          .build();

  @BeforeEach
  void setUp() {
    this.repository = mock();
    this.executor = mock();
    this.handover = mock();
    this.execute =
        new ExecuteDueActions(
            this.repository, this.executor, this.handover, Clock.fixed(NOW, ZoneOffset.UTC));
    when(this.repository.claimDue(eq(NOW), anyString(), anyInt())).thenReturn(1);
    when(this.repository.getClaimed(anyString())).thenReturn(List.of(this.action));
    when(this.handover.stillQueued(any())).thenReturn(true);
  }

  @Test
  void aDueActionIsExecutedAndDone() throws Exception {
    ExecuteDueActions.Result result = this.execute.execute();

    assertThat(result)
        .as("the claimed action should be executed")
        .isEqualTo(new ExecuteDueActions.Result(1, 0, 0, 0));
    verify(this.repository).markDone("7", NOW);
    verify(this.handover).executed(this.action);
  }

  @Test
  void aFailingActionIsMarkedFailed() throws Exception {
    doThrow(new IllegalStateException("no channel")).when(this.executor).execute(this.action);

    this.execute.execute();

    verify(this.repository).markFailed("7", NOW, "no channel");
  }

  @Test
  void anActionTheFormerWorldRanIsNotRunAgain() throws Exception {
    when(this.handover.stillQueued(this.action)).thenReturn(false);

    ExecuteDueActions.Result result = this.execute.execute();

    assertThat(result.skipped()).as("the action should count as run by the former world").isOne();
    verify(this.executor, never()).execute(any());
    verify(this.repository).markDone("7", NOW);
  }

  @Test
  void leftBehindClaimsArePutBack() {
    this.execute.execute();

    verify(this.repository).releaseStaleClaims(NOW.minus(ExecuteDueActions.STALE_CLAIM));
  }

  @Test
  void aFullBatchIsFollowedByAnother() {
    when(this.repository.claimDue(eq(NOW), anyString(), anyInt()))
        .thenReturn(ExecuteDueActions.BATCH, 0);
    when(this.repository.getClaimed(anyString())).thenReturn(List.of());

    this.execute.execute();

    verify(this.repository, org.mockito.Mockito.times(2)).claimDue(eq(NOW), anyString(), anyInt());
  }
}
