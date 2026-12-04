package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;
import java.time.Clock;

/** Enables or disables a task. */
public final class SetScheduledTaskEnabled {

  private final ScheduledTaskRepository repository;
  private final TaskPreparer preparer;
  private final AccessControl access;
  private final Clock clock;

  @Inject
  public SetScheduledTaskEnabled(
      ScheduledTaskRepository repository,
      TaskPreparer preparer,
      AccessControl access,
      Clock clock) {
    this.repository = repository;
    this.preparer = preparer;
    this.access = access;
    this.clock = clock;
  }

  /**
   * Enables or disables a task. Enabling a recurring task works out its next run from now on, so
   * that the time it was off does not count as a missed run.
   *
   * @throws AccessDeniedException if the user may not manage tasks
   * @throws TaskNotFoundException if there is no such task
   */
  public void execute(String id, boolean enabled) {
    if (!this.access.isTaskManageable()) {
      throw new AccessDeniedException("managing tasks is not allowed");
    }
    ScheduledTask task =
        this.repository
            .get(id)
            .orElseThrow(() -> new TaskNotFoundException("there is no task with the id " + id));
    this.preparer.requireNotEntryAction(task);
    ScheduledTask.Builder changed = task.toBuilder().enabled(enabled);
    if (enabled && !task.enabled() && task.trigger() instanceof TaskTrigger.Cron) {
      changed.nextRun(this.preparer.nextRun(task.trigger(), this.clock.instant()));
    }
    this.repository.update(changed.build());
  }
}
