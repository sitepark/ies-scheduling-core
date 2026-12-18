package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Instant;

/** Changes the name, trigger, parameters, misfire, enabled flag and notification of a task. */
public final class UpdateScheduledTask {

  private final ScheduledTaskRepository repository;
  private final TaskPreparer preparer;
  private final AccessControl access;
  private final Clock clock;

  @Inject
  public UpdateScheduledTask(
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
   * Changes a task. The type, key, subject and creator stay. If the trigger changes, the next run
   * follows the new trigger, and a finished one-time task waits for it. A task that runs now keeps
   * running; the change counts from its next run. A change without a notification removes it.
   *
   * @param id the id of the task
   * @param changes the new values
   * @throws AccessDeniedException if the user may not manage tasks
   * @throws TaskNotFoundException if there is no such task
   * @throws InvalidTaskParametersException if the parameters do not match those of the type
   */
  public void execute(String id, ScheduledTask changes) {
    if (!this.access.isTaskManageable()) {
      throw new AccessDeniedException("managing tasks is not allowed");
    }
    ScheduledTask task =
        this.repository
            .get(id)
            .orElseThrow(() -> new TaskNotFoundException("there is no task with the id " + id));
    this.preparer.requireNotEntryAction(task);
    ScheduledTask merged =
        task.toBuilder()
            .name(changes.name())
            .trigger(changes.trigger())
            .parameters(changes.parameters())
            .misfire(changes.misfire())
            .enabled(changes.enabled())
            .notification(changes.notification().orElse(null))
            .build();
    merged = this.preparer.validate(merged);
    if (!task.trigger().equals(changes.trigger())) {
      Instant nextRun = this.preparer.nextRun(changes.trigger(), this.clock.instant());
      TaskStatus status =
          task.status() == TaskStatus.RUNNING ? TaskStatus.RUNNING : TaskStatus.PENDING;
      merged = merged.toBuilder().nextRun(nextRun).status(status).build();
    }
    this.repository.update(merged);
  }
}
