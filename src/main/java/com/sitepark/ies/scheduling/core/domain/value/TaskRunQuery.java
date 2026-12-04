package com.sitepark.ies.scheduling.core.domain.value;

import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The runs to list, the latest first.
 *
 * @param taskId only runs of this task, {@code null} for all
 * @param types only runs of tasks of these types, empty for all
 * @param states only runs in these states, empty for all
 * @param from only runs that started at or after this point in time
 * @param to only runs that started before this point in time
 * @param limit the largest number of runs
 */
public record TaskRunQuery(
    @Nullable String taskId,
    Set<String> types,
    Set<RunState> states,
    @Nullable Instant from,
    @Nullable Instant to,
    int limit) {

  public TaskRunQuery {
    types = Set.copyOf(Objects.requireNonNull(types, "types is null"));
    states = Set.copyOf(Objects.requireNonNull(states, "states is null"));
    if (limit <= 0) {
      throw new IllegalArgumentException("limit must be positive");
    }
  }

  /** The latest runs of any task. */
  public static TaskRunQuery latest(int limit) {
    return new TaskRunQuery(null, Set.of(), Set.of(), null, null, limit);
  }
}
