package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;
import java.util.List;

/** Lists the task types that are registered. */
public final class GetTaskTypes {

  private final TaskTypeRegistry types;
  private final AccessControl access;

  @Inject
  public GetTaskTypes(TaskTypeRegistry types, AccessControl access) {
    this.types = types;
    this.access = access;
  }

  /**
   * The ids of the registered types, ordered.
   *
   * @throws AccessDeniedException if the user may not see tasks
   */
  public List<String> execute() {
    if (!this.access.isTaskViewable()) {
      throw new AccessDeniedException("viewing tasks is not allowed");
    }
    return this.types.getAll().stream().map(ScheduledTaskType::id).toList();
  }
}
