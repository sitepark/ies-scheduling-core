package com.sitepark.ies.scheduling.core.domain.value;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;

/** When a task runs: once at a point in time or repeatedly by a cron expression. */
public sealed interface TaskTrigger {

  /**
   * Runs once.
   *
   * @param at the point in time
   */
  record Once(Instant at) implements TaskTrigger {
    public Once {
      Objects.requireNonNull(at, "at is null");
    }
  }

  /**
   * Runs repeatedly.
   *
   * @param expression a cron expression with six fields (seconds first)
   * @param zone the time zone the expression is evaluated in
   */
  record Cron(String expression, ZoneId zone) implements TaskTrigger {
    public Cron {
      Objects.requireNonNull(expression, "expression is null");
      Objects.requireNonNull(zone, "zone is null");
    }
  }
}
