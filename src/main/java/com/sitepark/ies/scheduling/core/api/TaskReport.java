package com.sitepark.ies.scheduling.core.api;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What a run reports beyond its status, for the notification of the task. It is the same for every
 * channel of the notification.
 *
 * @param outcome how the run went
 * @param summary a short text about the run, {@code null} for none
 * @param data further values, e.g. the counts of an import, by name
 * @param link a link to the details of the run, {@code null} for none
 */
public record TaskReport(
    TaskOutcome outcome,
    @Nullable String summary,
    Map<String, String> data,
    @Nullable String link) {

  public TaskReport {
    Objects.requireNonNull(outcome, "outcome is null");
    data = Map.copyOf(Objects.requireNonNull(data, "data is null"));
  }

  /** A report with an outcome and nothing else. */
  public static TaskReport of(TaskOutcome outcome) {
    return new TaskReport(outcome, null, Map.of(), null);
  }

  /** The short text about the run. */
  public Optional<String> summaryIfAny() {
    return Optional.ofNullable(this.summary);
  }

  /** The link to the details of the run. */
  public Optional<String> linkIfAny() {
    return Optional.ofNullable(this.link);
  }
}
