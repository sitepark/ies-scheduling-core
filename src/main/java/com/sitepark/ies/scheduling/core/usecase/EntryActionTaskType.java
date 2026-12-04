package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.port.ExecutionHandover;
import com.sitepark.ies.scheduling.core.port.ScheduledActionExecutor;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import jakarta.inject.Inject;
import java.util.Map;

/**
 * The scheduled action of an entry: publishes, withdraws or deletes it once at its point in time.
 * While the scheduler of the former world still exists, an action it has run already is not run
 * again.
 */
@SuppressWarnings("PMD.AvoidFieldNameMatchingMethodName")
public final class EntryActionTaskType implements ScheduledTaskType {

  /** The id of the type. */
  public static final String ID = "entry-action";

  private final ScheduledActionRepository actions;
  private final ScheduledActionExecutor executor;
  private final ExecutionHandover handover;

  @Inject
  public EntryActionTaskType(
      ScheduledActionRepository actions,
      ScheduledActionExecutor executor,
      ExecutionHandover handover) {
    this.actions = actions;
    this.executor = executor;
    this.handover = handover;
  }

  @Override
  public String id() {
    return ID;
  }

  @Override
  public String name() {
    return "Entry action";
  }

  /** Each entry has its own actions. */
  @Override
  public boolean singleton() {
    return false;
  }

  @Override
  public TaskResult run(TaskRunContext context) throws Exception {
    ScheduledAction action =
        this.actions
            .get(context.taskId())
            .orElseThrow(
                () -> new IllegalStateException("no scheduled action " + context.taskId()));
    if (!this.handover.stillQueued(action)) {
      return TaskResult.done(Map.of("skipped", "run by the former world"));
    }
    this.executor.execute(action);
    this.handover.executed(action);
    return TaskResult.done(Map.of());
  }
}
