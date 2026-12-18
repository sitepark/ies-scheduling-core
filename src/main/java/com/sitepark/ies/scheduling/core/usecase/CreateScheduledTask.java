package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.exception.EntryActionReadOnlyException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException;
import com.sitepark.ies.scheduling.core.domain.exception.TaskTypeSingletonException;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.CurrentUser;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import com.sitepark.ies.sharedkernel.security.AccessDeniedException;
import jakarta.inject.Inject;
import java.time.Clock;

/** Creates a task. */
public final class CreateScheduledTask {

  private final ScheduledTaskRepository repository;
  private final TaskPreparer preparer;
  private final AccessControl access;
  private final CurrentUser currentUser;
  private final Clock clock;

  @Inject
  public CreateScheduledTask(
      ScheduledTaskRepository repository,
      TaskPreparer preparer,
      AccessControl access,
      CurrentUser currentUser,
      Clock clock) {
    this.repository = repository;
    this.preparer = preparer;
    this.access = access;
    this.currentUser = currentUser;
    this.clock = clock;
  }

  /**
   * Stores a new task: it waits for its first run, the creator is the current user. The state of a
   * run and an id in the task are ignored.
   *
   * @return the id of the new task
   * @throws AccessDeniedException if the user may not manage tasks
   * @throws InvalidTaskException if the task has a key (only the system sets keys), a blank
   *     name or an invalid notification
   * @throws EntryActionReadOnlyException for an entry action
   * @throws InvalidTaskParametersException if the parameters do not match those of the type
   * @throws TaskTypeSingletonException if the type has one task at most and it exists
   */
  public String execute(ScheduledTask task) {
    if (!this.access.isTaskManageable()) {
      throw new AccessDeniedException("managing tasks is not allowed");
    }
    if (task.key().isPresent()) {
      throw new InvalidTaskException("only the system sets the key of a task");
    }
    this.preparer.requireNotEntryAction(task);
    ScheduledTask valid = this.preparer.validate(task);
    if (this.preparer.type(task.type()).singleton()
        && !this.repository.getByType(task.type()).isEmpty()) {
      throw new TaskTypeSingletonException(task.type());
    }
    ScheduledTask created =
        valid.toBuilder()
            .id(null)
            .status(TaskStatus.PENDING)
            .createdBy(this.currentUser.userId().orElse(null))
            .nextRun(this.preparer.nextRun(task.trigger(), this.clock.instant()))
            .lastRunAt(null)
            .lastResult(null)
            .lastError(null)
            .build();
    return this.repository.create(created);
  }
}
