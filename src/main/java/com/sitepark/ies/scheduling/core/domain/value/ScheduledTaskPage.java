package com.sitepark.ies.scheduling.core.domain.value;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import java.util.List;
import java.util.Objects;

/**
 * A page of tasks.
 *
 * @param items the tasks of the page
 * @param total the number of all tasks that match
 * @param offset the number of tasks skipped
 * @param limit the size of the page
 */
public record ScheduledTaskPage(List<ScheduledTask> items, long total, int offset, int limit) {
  public ScheduledTaskPage {
    items = List.copyOf(Objects.requireNonNull(items, "items is null"));
  }
}
