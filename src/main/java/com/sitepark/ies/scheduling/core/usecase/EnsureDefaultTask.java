package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.value.Misfire;
import com.sitepark.ies.scheduling.core.domain.value.RegisteredTaskType;
import com.sitepark.ies.scheduling.core.domain.value.TaskOrigin;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import jakarta.inject.Inject;
import java.time.Clock;
import java.util.Map;
import java.util.Optional;

/**
 * Creates the task of a type with a default schedule, when the type is known for the first time.
 * The task has the type id as key, so it is found again and cannot be removed. A task of the system
 * is enabled at once; a task of an extension or a module is created disabled, as an administrator
 * decides when it starts, e.g. an import that removes what its source no longer has.
 *
 * <p>It is called by the system, e.g. at the start and when an extension registers its types, and
 * checks no rights. An existing task is never changed, even if the default schedule changed.
 */
public final class EnsureDefaultTask {

  private final ScheduledTaskRepository repository;
  private final TaskPreparer preparer;
  private final Clock clock;

  @Inject
  public EnsureDefaultTask(ScheduledTaskRepository repository, TaskPreparer preparer, Clock clock) {
    this.repository = repository;
    this.preparer = preparer;
    this.clock = clock;
  }

  /**
   * Creates the task of the type if it has a default schedule and no task yet: enabled for a type
   * of the system, disabled otherwise.
   *
   * @return the id of the created task, empty if none was created
   */
  public Optional<String> execute(RegisteredTaskType registered) {
    return this.execute(registered, registered.origin() == TaskOrigin.SYSTEM);
  }

  /**
   * Creates the task of the type if it has a default schedule and no task yet, enabled or not,
   * e.g. enabled for a service of a module that ran by itself so far.
   *
   * @param enabled whether the created task is enabled
   * @return the id of the created task, empty if none was created
   */
  public Optional<String> execute(RegisteredTaskType registered, boolean enabled) {
    ScheduledTaskType type = registered.type();
    Optional<TaskTrigger.Cron> schedule = type.defaultSchedule();
    if (schedule.isEmpty()
        || this.repository.getByKey(type.id()).isPresent()
        || (type.singleton() && !this.repository.getByType(type.id()).isEmpty())) {
      return Optional.empty();
    }
    ScheduledTask task =
        this.preparer.validate(
            ScheduledTask.builder()
                .key(type.id())
                .type(type.id())
                .name(type.name())
                .trigger(schedule.get())
                .parameters(Map.of())
                .misfire(Misfire.SKIP)
                .enabled(enabled)
                .notification(type.defaultNotification().orElse(null))
                .build());
    return Optional.of(
        this.repository.create(
            task.toBuilder()
                .status(TaskStatus.PENDING)
                .nextRun(this.preparer.nextRun(task.trigger(), this.clock.instant()))
                .build()));
  }
}
