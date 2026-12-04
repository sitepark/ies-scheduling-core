package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.domain.value.ActionKind;
import com.sitepark.ies.scheduling.core.domain.value.ActionStatus;
import com.sitepark.ies.scheduling.core.port.ExecutionHandover;
import com.sitepark.ies.scheduling.core.port.ScheduledActionExecutor;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"PMD.UnitTestContainsTooManyAsserts", "PMD.SingularField"})
class EntryActionTaskTypeTest {

  private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

  private final ScheduledAction action =
      ScheduledAction.builder()
          .id("7")
          .entryId("100560100000019673")
          .kind(ActionKind.DEPUBLISH)
          .dueAt(NOW)
          .status(ActionStatus.RUNNING)
          .build();

  private ScheduledActionRepository actions;
  private ScheduledActionExecutor executor;
  private ExecutionHandover handover;
  private EntryActionTaskType type;

  @BeforeEach
  void setUp() {
    this.actions = mock();
    this.executor = mock();
    this.handover = mock();
    this.type = new EntryActionTaskType(this.actions, this.executor, this.handover);
    when(this.actions.get("7")).thenReturn(Optional.of(this.action));
    when(this.handover.stillQueued(this.action)).thenReturn(true);
  }

  private static TaskRunContext context(String id) {
    return new TaskRunContext() {
      @Override
      public String taskId() {
        return id;
      }

      @Override
      public String taskName() {
        return "DEPUBLISH 100560100000019673";
      }

      @Override
      public Map<String, Object> parameters() {
        return Map.of();
      }

      @Override
      public RunCause cause() {
        return RunCause.SCHEDULE;
      }

      @Override
      public Instant scheduledFor() {
        return NOW;
      }
    };
  }

  @Test
  void theIdIsEntryAction() {
    assertThat(this.type.id()).as("id").isEqualTo("entry-action");
  }

  @Test
  void theActionIsExecutedAndHandedOver() throws Exception {
    TaskResult result = this.type.run(context("7"));

    assertThat(result).as("done").isEqualTo(TaskResult.done(Map.of()));
    verify(this.executor).execute(this.action);
    verify(this.handover).executed(this.action);
  }

  @Test
  void anActionTheFormerWorldRanIsNotRunAgain() throws Exception {
    when(this.handover.stillQueued(this.action)).thenReturn(false);

    TaskResult result = this.type.run(context("7"));

    assertThat(result.summary()).as("noted as skipped").containsKey("skipped");
    verify(this.executor, never()).execute(this.action);
  }

  @Test
  void aMissingActionFails() {
    assertThatThrownBy(() -> this.type.run(context("8")))
        .as("the action must exist")
        .isInstanceOf(IllegalStateException.class);
  }
}
