package com.sitepark.ies.scheduling.core.domain.value;

/** What happens with a due date that was missed, e.g. while the IES was stopped. */
public enum Misfire {
  /** The missed date is skipped; the task waits for the next one. */
  SKIP,
  /** The task runs once at once, however many dates were missed. */
  RUN_ONCE
}
