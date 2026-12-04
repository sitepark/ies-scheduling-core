package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import jakarta.inject.Inject;
import java.util.Objects;

/** Removes the scheduled actions of an entry, e.g. when the entry is removed. */
public final class RemoveScheduledActions {

  private final ScheduledActionRepository repository;

  @Inject
  public RemoveScheduledActions(ScheduledActionRepository repository) {
    this.repository = repository;
  }

  public void execute(String entryId) {
    this.repository.removeByEntry(Objects.requireNonNull(entryId, "entryId must not be null"));
  }
}
