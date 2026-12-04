package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskSubject;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** The stored tasks. */
public interface ScheduledTaskRepository {

  /**
   * Stores a new task.
   *
   * @return the generated id
   */
  String create(ScheduledTask task);

  /** Replaces the stored values of the task with the given id; the state of a run is kept. */
  void update(ScheduledTask task);

  Optional<ScheduledTask> get(String id);

  Optional<ScheduledTask> getByKey(String key);

  /** The tasks of a type, ordered by id. */
  List<ScheduledTask> getByType(String type);

  /** The tasks of a subject, ordered by id. */
  List<ScheduledTask> getBySubject(TaskSubject subject);

  /** All tasks, ordered by id. */
  List<ScheduledTask> getAll();

  /** Removes a task. */
  void remove(String id);

  /** Removes the tasks of a subject. */
  void removeBySubject(TaskSubject subject);

  /**
   * Claims pending, enabled tasks that are due, the earliest first: they become running and get the
   * token and a heartbeat.
   *
   * @return the number of claimed tasks
   */
  int claimDue(Instant now, String token, int limit);

  /** The tasks claimed with a token. */
  List<ScheduledTask> getClaimed(String token);

  /** Renews the heartbeat of the running tasks claimed with the tokens. */
  void heartbeat(Collection<String> tokens, Instant now);

  /**
   * Puts running tasks back whose heartbeat is older than a point in time, e.g. after a crash.
   *
   * @return the number of released tasks
   */
  int releaseStaleClaims(Instant heartbeatBefore);

  /**
   * Ends a one-time task: it becomes done or failed and has no next run.
   *
   * @param error the reason of a failure, {@code null} if it is done
   */
  void finishOnce(String id, TaskResultStatus result, Instant at, @Nullable String error);

  /**
   * Ends the run of a recurring task: it waits for its next run again.
   *
   * @param nextRun the next point in time, {@code null} if there is none
   * @param error the reason of a failure, {@code null} if it is done
   */
  void reschedule(
      String id,
      @Nullable Instant nextRun,
      TaskResultStatus result,
      Instant at,
      @Nullable String error);
}
