package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The task types the scheduling knows: those of the system, given at the start, and those that
 * extensions register while they run.
 *
 * <p>It must exist once per instance.
 */
@Singleton
public final class TaskTypeRegistry {

  private final Map<String, ScheduledTaskType> types = new ConcurrentHashMap<>();

  @Inject
  public TaskTypeRegistry(Set<ScheduledTaskType> types) {
    types.forEach(this::register);
  }

  /**
   * Registers a type.
   *
   * @throws IllegalStateException if another type with the same id is registered
   */
  public void register(ScheduledTaskType type) {
    ScheduledTaskType known = this.types.putIfAbsent(type.id(), type);
    if (known != null && !known.equals(type)) {
      throw new IllegalStateException("task type " + type.id() + " is already registered");
    }
  }

  /** Removes a type; its tasks stay but cannot run until it is registered again. */
  public void unregister(ScheduledTaskType type) {
    this.types.remove(type.id(), type);
  }

  /** The type with the given id. */
  public Optional<ScheduledTaskType> get(String id) {
    return Optional.ofNullable(this.types.get(id));
  }

  /** All types, ordered by id. */
  public List<ScheduledTaskType> getAll() {
    return this.types.values().stream().sorted((a, b) -> a.id().compareTo(b.id())).toList();
  }
}
