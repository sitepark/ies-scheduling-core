package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.value.ScheduledTaskPage;
import com.sitepark.ies.scheduling.core.domain.value.ScheduledTaskQuery;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;

/** Lists the tasks that match a filter, a page at a time. */
public final class GetScheduledTasks {

  private final ScheduledTaskRepository repository;
  private final AccessControl access;

  @Inject
  public GetScheduledTasks(ScheduledTaskRepository repository, AccessControl access) {
    this.repository = repository;
    this.access = access;
  }

  /**
   * Lists a page of the tasks that match the query.
   *
   * @throws AccessDeniedException if the user may not see tasks
   */
  public ScheduledTaskPage execute(ScheduledTaskQuery query) {
    if (!this.access.isTaskViewable()) {
      throw new AccessDeniedException("viewing tasks is not allowed");
    }
    return new ScheduledTaskPage(
        this.repository.find(query),
        this.repository.count(query.filter()),
        query.offset(),
        query.limit());
  }
}
