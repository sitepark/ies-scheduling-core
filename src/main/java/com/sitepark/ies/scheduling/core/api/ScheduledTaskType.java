package com.sitepark.ies.scheduling.core.api;

import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import java.util.List;
import java.util.Optional;

/**
 * A kind of task the scheduling runs, e.g. the scheduled action of an entry, a cleanup of the
 * system or an import of an extension. A stored task names its type by {@link #id()}; the
 * scheduling looks the type up when the task is due and calls {@link #run(TaskRunContext)}.
 *
 * <p>Besides the id and the run, a type describes itself with default methods: its name, the
 * schema of its parameters, a schedule the system creates its task with, whether it has one task
 * at most and how it runs.
 */
public interface ScheduledTaskType {

  /** The message type of the notification of a type that names none. */
  String DEFAULT_NOTIFICATION_MESSAGE_TYPE = "scheduled-task-report";

  /** The id of the type, stored with each task, e.g. {@code entry-action}. */
  String id();

  /** The name of the type as the administration shows it; the id by default. */
  default String name() {
    return this.id();
  }

  /**
   * The parameters a task of this type takes; the parameters of a task are checked against them.
   * None by default.
   */
  default List<TaskParameter> parameters() {
    return List.of();
  }

  /**
   * The schedule of the task the system creates for this type, with the type id as key, when it
   * does not exist yet. A type of the system gets an enabled task, a type of an extension or a
   * module a disabled one, which an administrator enables. None by default: tasks of the type are
   * only created by hand.
   */
  default Optional<TaskTrigger.Cron> defaultSchedule() {
    return Optional.empty();
  }

  /**
   * Whether there is one task of this type at most, e.g. an import that removes what its source
   * no longer has. True by default.
   */
  default boolean singleton() {
    return true;
  }

  /**
   * The notification a task of this type gets when the system creates it with the {@link
   * #defaultSchedule()}; an administrator changes it later. None by default.
   */
  default Optional<TaskNotification> defaultNotification() {
    return Optional.empty();
  }

  /**
   * The message type of the notification of a run, by which a channel chooses its template, e.g.
   * the e-mail template {@code notification:scheduled-task-report}. Types with a report of their
   * own, e.g. an import, name their own.
   */
  default String notificationMessageType() {
    return DEFAULT_NOTIFICATION_MESSAGE_TYPE;
  }

  /** How the scheduling runs a task of this type; {@link RunMode#INLINE} by default. */
  default RunMode runMode() {
    return RunMode.INLINE;
  }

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
