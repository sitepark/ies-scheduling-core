package com.sitepark.ies.scheduling.core.port;

/** The rights of the current user on the scheduling. */
public interface AccessControl {

  /** Whether the user may see the tasks, their types and their runs. */
  boolean isTaskViewable();

  /** Whether the user may create, change, enable and remove tasks and set the run retention. */
  boolean isTaskManageable();

  /** Whether the user may start and cancel runs. */
  boolean isTaskRunnable();
}
