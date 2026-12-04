package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.value.TaskSubject;
import java.util.List;
import java.util.Optional;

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
}
