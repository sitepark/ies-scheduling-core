package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.exception.TaskRunNotFoundException;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;

/** Asks a running run to cancel. */
public final class CancelTaskRun {

  private final TaskRunner runner;
  private final AccessControl access;

  @Inject
  public CancelTaskRun(TaskRunner runner, AccessControl access) {
    this.runner = runner;
    this.access = access;
  }

  /**
   * Asks the run to cancel. It stops when its type notices the request, so a run that never checks
   * for it ends as it would have.
   *
   * @throws AccessDeniedException if the user may not run tasks
   * @throws TaskRunNotFoundException if no run with this id runs on this instance
   */
  public void execute(String runId) {
    if (!this.access.isTaskRunnable()) {
      throw new AccessDeniedException("canceling runs is not allowed");
    }
    if (!this.runner.cancel(runId)) {
      throw new TaskRunNotFoundException("no run with the id " + runId + " runs on this instance");
    }
  }
}
