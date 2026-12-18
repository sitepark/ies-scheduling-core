package com.sitepark.ies.scheduling.core.api;

import java.time.Instant;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** What a task type gets to know about the run of a task. */
public interface TaskRunContext {

  /** The id of the task. */
  String taskId();

  /** The name of the task. */
  String taskName();

  /** The parameters of the task, as stored. */
  Map<String, Object> parameters();

  /** Why the task runs. */
  RunCause cause();

  /** The point in time the run was planned for. */
  Instant scheduledFor();

  /**
   * Whether someone asked to cancel the run. A long run checks this now and then and returns
   * {@link TaskResult#canceled(Map)}; a run that never checks it cannot be canceled.
   */
  default boolean isCanceled() {
    return false;
  }

  /**
   * Reports the progress of the run. A type that runs in the {@link RunMode#BACKGROUND} shows it
   * in the administration; otherwise it is ignored.
   *
   * @param total the number of steps, 0 if unknown
   * @param done the number of steps done
   * @param info what the run is doing, e.g. the current item
   */
  default void progress(long total, long done, @Nullable String info) {
    // ignored unless the run shows its progress
  }

  /**
   * Reports the background execution of the IES that does the work of a type of the {@link
   * RunMode#INLINE}, e.g. one with its own parallel operations. The run then shows its progress
   * and keeps its id. A type of the {@link RunMode#BACKGROUND} already has one and does not call
   * it.
   *
   * @param executionId the id of the background execution
   */
  default void executionStarted(String executionId) {
    // ignored unless the run keeps its execution
  }
}
