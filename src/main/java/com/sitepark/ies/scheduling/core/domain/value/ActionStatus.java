package com.sitepark.ies.scheduling.core.domain.value;

/** The state of a scheduled action. */
public enum ActionStatus {

  /** Waits for its point in time. */
  PENDING,

  /** Claimed by a scheduler and being executed. */
  RUNNING,

  /** Executed, or its point in time passed before it was scheduled. */
  DONE,

  /** The execution failed. */
  FAILED
}
