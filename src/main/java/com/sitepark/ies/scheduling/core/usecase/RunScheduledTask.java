package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.exception.TaskAlreadyRunningException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskNotFoundException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskTypeNotFoundException;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.CurrentUser;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.scheduling.core.port.TaskRunExecutor;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;
import java.time.Clock;
import java.util.UUID;

/**
 * Starts a task now, whether it is enabled or not. The run is asynchronous, has a heartbeat like
 * the scheduled ones and is not an extra run of a recurring task: its next point in time stays.
 */
@SuppressWarnings("PMD.AvoidCatchingGenericException")
public final class RunScheduledTask {

  private final ScheduledTaskRepository repository;
  private final TaskRunner runner;
  private final TaskTypeRegistry types;
  private final TaskPreparer preparer;
  private final TaskRunExecutor executor;
  private final AccessControl access;
  private final CurrentUser currentUser;
  private final Clock clock;

  @Inject
  public RunScheduledTask(
      ScheduledTaskRepository repository,
      TaskRunner runner,
      TaskTypeRegistry types,
      TaskPreparer preparer,
      TaskRunExecutor executor,
      AccessControl access,
      CurrentUser currentUser,
      Clock clock) {
    this.repository = repository;
    this.runner = runner;
    this.types = types;
    this.preparer = preparer;
    this.executor = executor;
    this.access = access;
    this.currentUser = currentUser;
    this.clock = clock;
  }

  /**
   * Claims the task and starts its run on the executor.
   *
   * @return the run that started
   * @throws AccessDeniedException if the user may not run tasks
   * @throws TaskNotFoundException if there is no such task
   * @throws TaskTypeNotFoundException if the type of the task is not registered
   * @throws TaskAlreadyRunningException if the task runs already
   */
  public TaskRun execute(String id) {
    if (!this.access.isTaskRunnable()) {
      throw new AccessDeniedException("running tasks is not allowed");
    }
    ScheduledTask task =
        this.repository
            .get(id)
            .orElseThrow(() -> new TaskNotFoundException("there is no task with the id " + id));
    this.preparer.requireNotEntryAction(task);
    if (this.types.get(task.type()).isEmpty()) {
      throw new TaskTypeNotFoundException("task type " + task.type() + " is not registered");
    }
    String token = UUID.randomUUID().toString();
    if (!this.repository.claim(id, token, this.clock.instant())) {
      throw new TaskAlreadyRunningException("the task runs already");
    }
    this.runner.track(token, 1);
    try {
      ScheduledTask claimed = this.repository.get(id).orElse(task);
      TaskRun run = this.runner.startManual(claimed, this.currentUser.userId().orElse(null));
      this.executor.execute(() -> this.runClaimed(claimed, run, token));
      return run;
    } catch (RuntimeException e) {
      // the claim stays without heartbeat and is put back later
      this.runner.release(token);
      throw e;
    }
  }

  private void runClaimed(ScheduledTask task, TaskRun run, String token) {
    try {
      this.runner.runStarted(task, run);
    } finally {
      this.runner.release(token);
    }
  }
}
