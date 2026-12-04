package com.sitepark.ies.scheduling.core.domain.entity;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.domain.value.RunState;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * A run of a task, as the list of the recent runs shows it. Runs are kept in memory only; the task
 * itself keeps the time and result of its last run.
 *
 * @param runId the id of the run
 * @param taskId the id of the task
 * @param type the type of the task
 * @param name the name of the task
 * @param cause why the task ran
 * @param startedBy the user that started the run by hand, {@code null} for the others
 * @param startedAt when the run started, or when the point in time was skipped
 * @param finishedAt when the run ended, {@code null} while it runs
 * @param state the state of the run
 * @param summary the key values the task type reported
 * @param error the reason of a failure or of a skip
 * @param executionId the id of the background execution of a run in the {@link
 *     com.sitepark.ies.scheduling.core.api.RunMode#BACKGROUND}, by which the administration shows
 *     its progress; {@code null} for the other runs and before the execution started
 */
public record TaskRun(
    String runId,
    String taskId,
    String type,
    String name,
    RunCause cause,
    @Nullable String startedBy,
    Instant startedAt,
    @Nullable Instant finishedAt,
    RunState state,
    Map<String, String> summary,
    @Nullable String error,
    @Nullable String executionId) {

  public TaskRun {
    Objects.requireNonNull(runId, "runId is null");
    Objects.requireNonNull(taskId, "taskId is null");
    Objects.requireNonNull(type, "type is null");
    Objects.requireNonNull(name, "name is null");
    Objects.requireNonNull(cause, "cause is null");
    Objects.requireNonNull(startedAt, "startedAt is null");
    Objects.requireNonNull(state, "state is null");
    summary = Map.copyOf(Objects.requireNonNull(summary, "summary is null"));
  }

  /** When the run ended. */
  public Optional<Instant> finishedAtIfAny() {
    return Optional.ofNullable(this.finishedAt);
  }

  /** The user that started the run by hand. */
  public Optional<String> startedByIfAny() {
    return Optional.ofNullable(this.startedBy);
  }

  /** The reason of a failure or of a skip. */
  public Optional<String> errorIfAny() {
    return Optional.ofNullable(this.error);
  }

  /** The id of the background execution of the run. */
  public Optional<String> executionIdIfAny() {
    return Optional.ofNullable(this.executionId);
  }

  /** The run with the id of its background execution. */
  public TaskRun withExecutionId(String executionId) {
    Objects.requireNonNull(executionId, "executionId is null");
    return new TaskRun(
        this.runId,
        this.taskId,
        this.type,
        this.name,
        this.cause,
        this.startedBy,
        this.startedAt,
        this.finishedAt,
        this.state,
        this.summary,
        this.error,
        executionId);
  }
}
