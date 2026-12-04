package com.sitepark.ies.scheduling.core.domain.value;

/** The state of a run of a task. */
public enum RunState {
  RUNNING,
  DONE,
  FAILED,
  CANCELED,
  /** The point in time passed without a run, e.g. because the previous run was still busy. */
  SKIPPED
}
