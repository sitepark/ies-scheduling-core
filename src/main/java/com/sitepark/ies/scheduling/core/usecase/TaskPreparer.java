package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.EntryActionReadOnlyException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTriggerException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskTypeNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.NextRunCalculator;
import jakarta.inject.Inject;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** Checks the values of a task that a user sets and works out its next run. */
public final class TaskPreparer {

  private final NextRunCalculator nextRunCalculator;
  private final TaskTypeRegistry types;

  @Inject
  public TaskPreparer(NextRunCalculator nextRunCalculator, TaskTypeRegistry types) {
    this.nextRunCalculator = nextRunCalculator;
    this.types = types;
  }

  /**
   * Entry actions belong to their article; the users of the scheduling only read them.
   *
   * @throws EntryActionReadOnlyException for an entry action
   */
  void requireNotEntryAction(ScheduledTask task) {
    if (EntryActionTaskType.ID.equals(task.type())) {
      throw new EntryActionReadOnlyException("entry actions are managed by their article");
    }
  }

  /**
   * Checks the values a user set on a task.
   *
   * @return the task with the defaults of the parameters it does not set
   * @throws InvalidTaskException if the name is blank or the notification is invalid
   * @throws InvalidTaskParametersException if the parameters do not match those of the type
   * @throws TaskTypeNotFoundException if the type is not registered
   * @throws InvalidTriggerException if the cron expression is invalid
   */
  ScheduledTask validate(ScheduledTask task) {
    if (task.name().isBlank()) {
      throw new InvalidTaskException("the name of a task must not be blank");
    }
    NotificationCheck.check(task.notification().orElse(null));
    ScheduledTaskType type = this.type(task.type());
    this.nextRun(task.trigger(), Instant.EPOCH);
    return task.toBuilder()
        .parameters(ParameterCheck.check(type.parameters(), task.parameters()))
        .build();
  }

  /**
   * The registered type with the given id.
   *
   * @throws TaskTypeNotFoundException if the type is not registered
   */
  ScheduledTaskType type(String id) {
    return this.types
        .get(id)
        .orElseThrow(() -> new TaskTypeNotFoundException("task type " + id + " is not registered"));
  }

  /**
   * The next point in time of a trigger: the point in time of a one-time trigger, whether it has
   * passed or not; the first one after {@code now} of a cron expression.
   *
   * @return {@code null} for an expression without a further point in time
   * @throws InvalidTriggerException if the cron expression is invalid
   */
  @Nullable Instant nextRun(TaskTrigger trigger, Instant now) {
    if (trigger instanceof TaskTrigger.Once once) {
      return once.at();
    }
    TaskTrigger.Cron cron = (TaskTrigger.Cron) trigger;
    try {
      return this.nextRunCalculator.next(cron, now).orElse(null);
    } catch (IllegalArgumentException e) {
      throw new InvalidTriggerException("invalid cron expression " + cron.expression(), e);
    }
  }
}
