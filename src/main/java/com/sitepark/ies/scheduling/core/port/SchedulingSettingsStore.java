package com.sitepark.ies.scheduling.core.port;

import java.util.Optional;

/** The settings of the scheduling that survive a restart. */
public interface SchedulingSettingsStore {

  /** How many ended runs are kept, empty if it was never set. */
  Optional<Integer> taskRunRetention();

  void setTaskRunRetention(int count);
}
