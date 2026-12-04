package com.sitepark.ies.scheduling.core.domain.value;

import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A page of tasks that match a filter.
 *
 * @param filter the condition, {@code null} for all tasks
 * @param sort the order
 * @param ascending the direction of the order
 * @param offset the number of tasks to skip
 * @param limit the size of the page
 */
public record ScheduledTaskQuery(
    @Nullable ScheduledTaskFilter filter,
    ScheduledTaskSort sort,
    boolean ascending,
    int offset,
    int limit) {

  /** The largest page. */
  public static final int MAX_LIMIT = 1000;

  /** The size of a page if none is given. */
  public static final int DEFAULT_LIMIT = 50;

  public ScheduledTaskQuery {
    Objects.requireNonNull(sort, "sort is null");
    if (offset < 0) {
      throw new IllegalArgumentException("offset must not be negative");
    }
    if (limit <= 0 || limit > MAX_LIMIT) {
      throw new IllegalArgumentException("limit must be between 1 and " + MAX_LIMIT);
    }
  }

  /** The first page of all tasks, the next ones first. */
  public static ScheduledTaskQuery firstPage() {
    return new ScheduledTaskQuery(null, ScheduledTaskSort.NEXT_RUN, true, 0, DEFAULT_LIMIT);
  }
}
