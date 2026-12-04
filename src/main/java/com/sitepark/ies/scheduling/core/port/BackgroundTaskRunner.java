package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.api.RunMode;
import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import java.util.function.Consumer;

/**
 * Runs a task type of the {@link RunMode#BACKGROUND} as a background execution of the IES, whose
 * progress the administration shows and which it can cancel.
 */
@SuppressWarnings("PMD.ImplicitFunctionalInterface")
public interface BackgroundTaskRunner {

  /**
   * Runs the type and waits until it ended.
   *
   * @param run the run as the history noted its start
   * @param type the type to run
   * @param context what the type gets to know; its progress goes to the background execution, and
   *     the type sees a cancel request of the scheduling and of the background execution
   * @param started gets the id of the background execution when it is created
   * @return the result of the type; {@link TaskResult#canceled} if the execution was canceled
   *     before the type ran
   * @throws InterruptedException if the thread was interrupted while waiting
   */
  TaskResult run(
      TaskRun run, ScheduledTaskType type, TaskRunContext context, Consumer<String> started)
      throws InterruptedException;
}
