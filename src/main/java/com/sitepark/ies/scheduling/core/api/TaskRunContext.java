package com.sitepark.ies.scheduling.core.api;

import java.time.Instant;
import java.util.Map;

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
}
