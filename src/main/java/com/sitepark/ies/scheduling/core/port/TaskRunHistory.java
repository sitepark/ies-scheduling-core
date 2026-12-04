package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.value.TaskRunQuery;
import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** The runs of the tasks: the running ones and a bounded list of the recent ones, in memory. */
public interface TaskRunHistory {

  /**
   * Notes that a run of the task started.
   *
   * @param startedBy the user that started the run by hand, {@code null} for the others
   */
  TaskRun started(ScheduledTask task, RunCause cause, @Nullable String startedBy, Instant at);

  /**
   * Notes the background execution of a running run, by which the administration shows its
   * progress. The run keeps it when it ends.
   */
  void attached(String runId, String executionId);

  /** Notes that a run ended. */
  void finished(TaskRun run, TaskResult result, Instant at);

  /** Notes that a point in time of the task passed without a run. */
  void skipped(ScheduledTask task, String reason, Instant at);

  /** The runs that ended or were skipped, the latest first. */
  List<TaskRun> recent(int limit);

  /** The runs that are still busy, the earliest first. */
  List<TaskRun> running();

  /** The running and the recent runs that match the query, the latest first. */
  List<TaskRun> find(TaskRunQuery query);

  /** Sets how many ended runs are kept; older ones are dropped at once. */
  void resize(int capacity);
}
