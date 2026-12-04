package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;
import java.util.Optional;

/** Reads one task by its id or its key. */
public final class GetScheduledTask {

  private final ScheduledTaskRepository repository;
  private final AccessControl access;

  @Inject
  public GetScheduledTask(ScheduledTaskRepository repository, AccessControl access) {
    this.repository = repository;
    this.access = access;
  }

  /**
   * Reads the task with the id.
   *
   * @throws AccessDeniedException if the user may not see tasks
   * @throws TaskNotFoundException if there is no such task
   */
  public ScheduledTask byId(String id) {
    return this.read(this.repository.get(id), "the id " + id);
  }

  /**
   * Reads the task with the key.
   *
   * @throws AccessDeniedException if the user may not see tasks
   * @throws TaskNotFoundException if there is no such task
   */
  public ScheduledTask byKey(String key) {
    return this.read(this.repository.getByKey(key), "the key " + key);
  }

  private ScheduledTask read(Optional<ScheduledTask> task, String what) {
    if (!this.access.isTaskViewable()) {
      throw new AccessDeniedException("viewing tasks is not allowed");
    }
    return task.orElseThrow(() -> new TaskNotFoundException("there is no task with " + what));
  }
}
