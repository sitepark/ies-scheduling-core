package com.sitepark.ies.scheduling.core.api;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * The outcome of the run of a task.
 *
 * @param status whether the run did its work
 * @param summary a few key values for the list of runs, e.g. the number of imported entries
 * @param error the reason of a failure or of a skipped run, {@code null} for a run that is done
 * @param report what the run reports for the notification of its task, {@code null} for none
 */
public record TaskResult(
    Status status,
    Map<String, String> summary,
    @Nullable String error,
    @Nullable TaskReport report) {

  /** Whether the run did its work. */
  public enum Status {
    DONE,
    FAILED,
    /** The run noticed {@link TaskRunContext#isCanceled()} and stopped before it was done. */
    CANCELED,
    /** The run had nothing to do, e.g. because the function it serves is switched off. */
    SKIPPED
  }

  public TaskResult {
    Objects.requireNonNull(status, "status is null");
    summary = Map.copyOf(Objects.requireNonNull(summary, "summary is null"));
  }

  /** A result without a report. */
  public TaskResult(Status status, Map<String, String> summary, @Nullable String error) {
    this(status, summary, error, null);
  }

  /** A run that did its work. */
  public static TaskResult done(Map<String, String> summary) {
    return new TaskResult(Status.DONE, summary, null);
  }

  /** A run that failed. */
  public static TaskResult failed(String error) {
    return new TaskResult(Status.FAILED, Map.of(), error);
  }

  /** A run that stopped because it was canceled. */
  public static TaskResult canceled(Map<String, String> summary) {
    return new TaskResult(Status.CANCELED, summary, null);
  }

  /**
   * A run that had nothing to do, e.g. because the function it serves is switched off. The list of
   * runs shows it as skipped with its reason.
   */
  public static TaskResult skipped(String reason) {
    return new TaskResult(
        Status.SKIPPED, Map.of(), Objects.requireNonNull(reason, "reason is null"));
  }

  /** The reason of a failure or of a skipped run. */
  public Optional<String> errorIfAny() {
    return Optional.ofNullable(this.error);
  }

  /** The result with a report for the notification of its task. */
  public TaskResult withReport(TaskReport report) {
    return new TaskResult(
        this.status, this.summary, this.error, Objects.requireNonNull(report, "report is null"));
  }

  /** What the run reports for the notification of its task. */
  public Optional<TaskReport> reportIfAny() {
    return Optional.ofNullable(this.report);
  }

  /**
   * How the run went: the outcome of its report; without one {@link TaskOutcome#OK} for a run that
   * is done and {@link TaskOutcome#PROBLEMS} for a failed one. A failed run has problems whatever
   * its report says.
   *
   * @return empty for a run that was canceled or skipped and reports nothing
   */
  public Optional<TaskOutcome> outcome() {
    if (this.status == Status.FAILED) {
      return Optional.of(TaskOutcome.PROBLEMS);
    }
    if (this.report != null) {
      return Optional.of(this.report.outcome());
    }
    return this.status == Status.DONE ? Optional.of(TaskOutcome.OK) : Optional.empty();
  }
}
