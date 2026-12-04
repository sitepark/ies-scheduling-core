package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.TaskRun;
import com.sitepark.ies.scheduling.core.domain.value.TaskRunQuery;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.TaskRunHistory;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;
import java.util.List;

/** Lists the runs that are running and the recent ones. */
public final class GetTaskRuns {

  private final TaskRunHistory history;
  private final AccessControl access;

  @Inject
  public GetTaskRuns(TaskRunHistory history, AccessControl access) {
    this.history = history;
    this.access = access;
  }

  /**
   * Lists the runs that match the query, the latest first.
   *
   * @throws AccessDeniedException if the user may not see tasks
   */
  public List<TaskRun> execute(TaskRunQuery query) {
    if (!this.access.isTaskViewable()) {
      throw new AccessDeniedException("viewing tasks is not allowed");
    }
    return this.history.find(query);
  }
}
