package com.sitepark.ies.scheduling.core.domain.value;

/** How the last run of a task ended. */
public enum TaskResultStatus {
  DONE,
  FAILED,
  CANCELED,
  SKIPPED
}
