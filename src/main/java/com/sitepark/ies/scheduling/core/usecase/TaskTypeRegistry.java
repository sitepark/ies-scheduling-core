package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.domain.value.RegisteredTaskType;
import com.sitepark.ies.scheduling.core.domain.value.TaskOrigin;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The task types the scheduling knows: those of the system, given at the start, and those that
 * extensions and modules register while they run.
 *
 * <p>It must exist once per instance.
 */
@Singleton
public final class TaskTypeRegistry {

  private final Map<String, RegisteredTaskType> types = new ConcurrentHashMap<>();

  /**
   * @param types the types of the system
   */
  @Inject
  public TaskTypeRegistry(Set<ScheduledTaskType> types) {
    types.forEach(type -> this.register(type, TaskOrigin.SYSTEM));
  }

  /**
   * Registers a type.
   *
   * @param origin where the type comes from
   * @return the registered type
   * @throws IllegalStateException if another type with the same id is registered
   */
  public RegisteredTaskType register(ScheduledTaskType type, TaskOrigin origin) {
    RegisteredTaskType registered = new RegisteredTaskType(type, origin);
    RegisteredTaskType known = this.types.putIfAbsent(type.id(), registered);
    if (known != null && !known.type().equals(type)) {
      throw new IllegalStateException("task type " + type.id() + " is already registered");
    }
    return known == null ? registered : known;
  }

  /** Removes a type; its tasks stay but cannot run until it is registered again. */
  public void unregister(ScheduledTaskType type) {
    RegisteredTaskType known = this.types.get(type.id());
    if (known != null && known.type().equals(type)) {
      this.types.remove(type.id(), known);
    }
  }

  /** The type with the given id. */
  public Optional<ScheduledTaskType> get(String id) {
    return this.getRegistered(id).map(RegisteredTaskType::type);
  }

  /** The type with the given id and where it comes from. */
  public Optional<RegisteredTaskType> getRegistered(String id) {
    return Optional.ofNullable(this.types.get(id));
  }

  /** All types, ordered by id. */
  public List<RegisteredTaskType> getAll() {
    return this.types.values().stream()
        .sorted(Comparator.comparing(RegisteredTaskType::id))
        .toList();
  }
}
