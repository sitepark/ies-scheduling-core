package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.SchedulingSettingsStore;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;

/** Reads how many ended runs are kept. */
public final class GetTaskRunRetention {

  /** The number of kept runs if it was never set. */
  public static final int DEFAULT = 200;

  private final SchedulingSettingsStore settings;
  private final AccessControl access;

  @Inject
  public GetTaskRunRetention(SchedulingSettingsStore settings, AccessControl access) {
    this.settings = settings;
    this.access = access;
  }

  /**
   * The number of ended runs that are kept.
   *
   * @throws AccessDeniedException if the user may not see tasks
   */
  public int execute() {
    if (!this.access.isTaskViewable()) {
      throw new AccessDeniedException("viewing tasks is not allowed");
    }
    return this.settings.taskRunRetention().orElse(DEFAULT);
  }
}
