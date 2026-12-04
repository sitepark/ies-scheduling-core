package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;

/** The scheduled actions of an entry with the version of the former world they came from. */
public final class GetScheduledActions {

  private final ScheduledActionRepository repository;

  @Inject
  public GetScheduledActions(ScheduledActionRepository repository) {
    this.repository = repository;
  }

  public Result execute(String entryId) {
    Objects.requireNonNull(entryId, "entryId must not be null");
    return new Result(
        this.repository.getByEntry(entryId), this.repository.getSourceVersion(entryId));
  }

  /**
   * The result.
   *
   * @param actions the actions, ordered by point in time
   * @param legacyVersion the version of the article they came from, empty if the entry has none
   */
  public record Result(List<ScheduledAction> actions, OptionalLong legacyVersion) {

    public Result {
      Objects.requireNonNull(actions, "actions must not be null");
      Objects.requireNonNull(legacyVersion, "legacyVersion must not be null");
      actions = List.copyOf(actions);
    }
  }
}
