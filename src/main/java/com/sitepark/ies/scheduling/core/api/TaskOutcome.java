package com.sitepark.ies.scheduling.core.api;

/** How a run that did its work went, by which the scheduling decides whom it notifies. */
public enum TaskOutcome {
  /** Nothing worth a look. */
  OK,
  /** The run did its work, but found something to look at, e.g. records it skipped. */
  WARNINGS,
  /** The run failed or did only part of its work. */
  PROBLEMS
}
