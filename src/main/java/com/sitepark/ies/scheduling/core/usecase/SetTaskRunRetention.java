package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskException;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.SchedulingSettingsStore;
import com.sitepark.ies.scheduling.core.port.TaskRunHistory;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;

/** Sets how many ended runs are kept, in the settings and in the history of this instance. */
public final class SetTaskRunRetention {

  /** The fewest runs that can be kept. */
  public static final int MIN = 1;

  /** The most runs that can be kept. */
  public static final int MAX = 10_000;

  private final SchedulingSettingsStore settings;
  private final TaskRunHistory history;
  private final AccessControl access;

  @Inject
  public SetTaskRunRetention(
      SchedulingSettingsStore settings, TaskRunHistory history, AccessControl access) {
    this.settings = settings;
    this.history = history;
    this.access = access;
  }

  /**
   * Sets the number of ended runs to keep.
   *
   * @throws AccessDeniedException if the user may not manage tasks
   * @throws InvalidTaskException if the count is out of range
   */
  public void execute(int count) {
    if (!this.access.isTaskManageable()) {
      throw new AccessDeniedException("managing tasks is not allowed");
    }
    if (count < MIN || count > MAX) {
      throw new InvalidTaskException("the run retention must be between " + MIN + " and " + MAX);
    }
    this.settings.setTaskRunRetention(count);
    this.history.resize(count);
  }
}
