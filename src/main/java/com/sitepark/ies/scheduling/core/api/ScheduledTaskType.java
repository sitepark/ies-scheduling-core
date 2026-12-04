package com.sitepark.ies.scheduling.core.api;

/**
 * A kind of task the scheduling runs, e.g. the scheduled action of an entry, a cleanup of the
 * system or an import of an extension. A stored task names its type by {@link #id()}; the
 * scheduling looks the type up when the task is due and calls {@link #run(TaskRunContext)}.
 *
 * <p>Further properties (name, origin, parameter schema, default schedule, singleton, run mode)
 * follow as default methods, so that existing types stay valid.
 */
public interface ScheduledTaskType {

  /** The id of the type, stored with each task, e.g. {@code entry-action}. */
  String id();

  /**
   * Runs a task of this type and returns when the work is done. A task never runs twice at the
   * same time.
   *
   * @param context the task and the cause of the run
   * @return the outcome of the run
   * @throws Exception if the run fails; the run then counts as failed with the message
   */
  @SuppressWarnings("PMD.SignatureDeclareThrowsException")
  TaskResult run(TaskRunContext context) throws Exception;
}
