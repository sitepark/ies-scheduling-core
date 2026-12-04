package com.sitepark.ies.scheduling.core.domain.value;

/** The state of a task in the table. {@code DONE} and {@code FAILED} only occur for one-time tasks. */
public enum TaskStatus {
  PENDING,
  RUNNING,
  DONE,
  FAILED
}
