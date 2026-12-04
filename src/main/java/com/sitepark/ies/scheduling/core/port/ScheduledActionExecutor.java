package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;

/** Executes a due action: publishes, withdraws or deletes. */
@SuppressWarnings("PMD.ImplicitFunctionalInterface")
public interface ScheduledActionExecutor {

  /**
   * Executes the action.
   *
   * @throws Exception if the action fails; it is then marked as failed
   */
  @SuppressWarnings("PMD.SignatureDeclareThrowsException")
  void execute(ScheduledAction action) throws Exception;
}
