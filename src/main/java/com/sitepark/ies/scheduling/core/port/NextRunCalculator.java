package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import java.time.Instant;
import java.util.Optional;

/** Calculates the points in time of a cron expression. */
@SuppressWarnings("PMD.ImplicitFunctionalInterface")
public interface NextRunCalculator {

  /**
   * The first point in time of the expression after the given one, in the time zone of the trigger.
   *
   * @return empty if the expression has no further point in time
   * @throws IllegalArgumentException if the expression is invalid
   */
  Optional<Instant> next(TaskTrigger.Cron cron, Instant after);
}
