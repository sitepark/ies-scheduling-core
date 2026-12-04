package com.sitepark.ies.scheduling.core.port;

/** Runs the job of a task asynchronously, with the access the scheduling runs its tasks with. */
@SuppressWarnings("PMD.ImplicitFunctionalInterface")
public interface TaskRunExecutor {

  void execute(Runnable job);
}
