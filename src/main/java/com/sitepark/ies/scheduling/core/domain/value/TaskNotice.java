package com.sitepark.ies.scheduling.core.domain.value;

import com.sitepark.ies.scheduling.core.api.TaskOutcome;
import com.sitepark.ies.scheduling.core.api.TaskReport;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * A run that the recipients of its task are told about.
 *
 * @param task the task as it is at the end of the run, with its notification
 * @param run the run as it started
 * @param result what the run returned
 * @param outcome how the run went, {@code null} for a run that was canceled or had nothing to do
 * @param finishedAt when the run ended
 * @param messageType the message type of the type of the task, e.g. {@code scheduled-task-report}
 */
public record TaskNotice(
    ScheduledTask task,
    TaskRun run,
    TaskResult result,
    @Nullable TaskOutcome outcome,
    Instant finishedAt,
    String messageType) {

  public TaskNotice {
    Objects.requireNonNull(task, "task is null");
    Objects.requireNonNull(run, "run is null");
    Objects.requireNonNull(result, "result is null");
    Objects.requireNonNull(finishedAt, "finishedAt is null");
    Objects.requireNonNull(messageType, "messageType is null");
  }

  /** How the run went. */
  public Optional<TaskOutcome> outcomeIfAny() {
    return Optional.ofNullable(this.outcome);
  }

  /** What the run reported beyond its status. */
  public Optional<TaskReport> reportIfAny() {
    return this.result.reportIfAny();
  }
}
