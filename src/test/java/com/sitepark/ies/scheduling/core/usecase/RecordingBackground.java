package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.port.BackgroundTaskRunner;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Runs the types in the calling thread as the execution "e1" and records the runs. */
final class RecordingBackground implements BackgroundTaskRunner {

  static final String EXECUTION = "e1";

  final List<String> runIds = new ArrayList<>();

  @Override
  @SuppressWarnings("PMD.AvoidCatchingGenericException")
  public TaskResult run(
      TaskRun run, ScheduledTaskType type, TaskRunContext context, Consumer<String> started) {
    this.runIds.add(run.runId());
    started.accept(EXECUTION);
    try {
      return type.run(context);
    } catch (Exception e) {
      return TaskResult.failed(String.valueOf(e.getMessage()));
    }
  }
}
