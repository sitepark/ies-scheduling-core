package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.SystemTaskNotRemovableException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskAlreadyRunningException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;

/** Removes a task. */
public final class RemoveScheduledTask {

  private final ScheduledTaskRepository repository;
  private final TaskPreparer preparer;
  private final AccessControl access;

  @Inject
  public RemoveScheduledTask(
      ScheduledTaskRepository repository, TaskPreparer preparer, AccessControl access) {
    this.repository = repository;
    this.preparer = preparer;
    this.access = access;
  }

  /**
   * Removes the task.
   *
   * @throws AccessDeniedException if the user may not manage tasks
   * @throws TaskNotFoundException if there is no such task
   * @throws SystemTaskNotRemovableException if the task has a key
   * @throws TaskAlreadyRunningException if the task runs
   */
  public void execute(String id) {
    if (!this.access.isTaskManageable()) {
      throw new AccessDeniedException("managing tasks is not allowed");
    }
    ScheduledTask task =
        this.repository
            .get(id)
            .orElseThrow(() -> new TaskNotFoundException("there is no task with the id " + id));
    this.preparer.requireNotEntryAction(task);
    if (task.key().isPresent()) {
      throw new SystemTaskNotRemovableException(
          "the task " + task.key().get() + " is a task of the system");
    }
    if (task.status() == TaskStatus.RUNNING) {
      throw new TaskAlreadyRunningException("the task runs; remove it after the run");
    }
    this.repository.remove(id);
  }
}
