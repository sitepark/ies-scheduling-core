package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.value.RunState;
import com.sitepark.ies.scheduling.core.domain.value.TaskRunQuery;
import com.sitepark.ies.scheduling.core.port.TaskRunHistory;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A history that keeps everything. */
@SuppressWarnings("PMD.AvoidFieldNameMatchingMethodName")
final class RecordingHistory implements TaskRunHistory {

  final List<TaskRun> runs = new ArrayList<>();
  final List<String> skipped = new ArrayList<>();

  private String lastStartedId;

  String lastStartedId() {
    return this.lastStartedId;
  }

  @Override
  public TaskRun started(
      ScheduledTask task, RunCause cause, @Nullable String startedBy, Instant at) {
    this.lastStartedId = UUID.randomUUID().toString();
    return new TaskRun(
        this.lastStartedId,
        task.id().orElseThrow(),
        task.type(),
        task.name(),
        cause,
        startedBy,
        at,
        null,
        RunState.RUNNING,
        Map.of(),
        null);
  }

  @Override
  public void finished(TaskRun run, TaskResult result, Instant at) {
    this.runs.add(
        new TaskRun(
            run.runId(),
            run.taskId(),
            run.type(),
            run.name(),
            run.cause(),
            run.startedBy(),
            run.startedAt(),
            at,
            switch (result.status()) {
              case DONE -> RunState.DONE;
              case FAILED -> RunState.FAILED;
              case CANCELED -> RunState.CANCELED;
            },
            result.summary(),
            result.error()));
  }

  @Override
  public void skipped(ScheduledTask task, String reason, Instant at) {
    this.skipped.add(reason.startsWith("missed") ? "missed" : reason);
  }

  @Override
  public List<TaskRun> recent(int limit) {
    return List.copyOf(this.runs);
  }

  @Override
  public List<TaskRun> running() {
    return List.of();
  }

  @Override
  public List<TaskRun> find(TaskRunQuery query) {
    return List.copyOf(this.runs);
  }

  @Override
  public void resize(int capacity) {
    // keeps everything
  }
}
