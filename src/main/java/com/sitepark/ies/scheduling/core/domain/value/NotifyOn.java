package com.sitepark.ies.scheduling.core.domain.value;

import com.sitepark.ies.scheduling.core.api.TaskOutcome;
import org.jspecify.annotations.Nullable;

/** Which runs of a task are notified. */
public enum NotifyOn {
  /** Runs with problems, including failed ones. */
  PROBLEMS,
  /** Runs with warnings or problems. */
  WARNINGS,
  /** Every run, also one that was canceled or had nothing to do. */
  ALWAYS;

  /**
   * Whether a run is notified.
   *
   * @param outcome how the run went, {@code null} for a run that was canceled or had nothing to do
   */
  public boolean includes(@Nullable TaskOutcome outcome) {
    if (this == ALWAYS || outcome == TaskOutcome.PROBLEMS) {
      return true;
    }
    return this == WARNINGS && outcome == TaskOutcome.WARNINGS;
  }
}
