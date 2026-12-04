package com.sitepark.ies.scheduling.core.domain.value;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import java.util.Objects;

/**
 * A task type as the scheduling knows it: the type and where it comes from.
 *
 * @param type the type
 * @param origin where it comes from
 */
public record RegisteredTaskType(ScheduledTaskType type, TaskOrigin origin) {

  public RegisteredTaskType {
    Objects.requireNonNull(type, "type is null");
    Objects.requireNonNull(origin, "origin is null");
  }

  /** The id of the type. */
  public String id() {
    return this.type.id();
  }
}
