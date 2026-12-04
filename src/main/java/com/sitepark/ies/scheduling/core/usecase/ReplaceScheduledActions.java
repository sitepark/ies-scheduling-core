package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.domain.value.ActionStatus;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.function.Predicate;

/**
 * Replaces the scheduled actions of an entry by the ones asked for. Actions that stay keep their
 * id and the state of their execution, so storing an unchanged article again neither repeats nor
 * forgets an action. A new action whose point in time has passed counts as done, as the former
 * world never ran such dates, unless the former scheduler still waits to run it.
 */
public final class ReplaceScheduledActions {

  private final ScheduledActionRepository repository;
  private final Clock clock;

  @Inject
  public ReplaceScheduledActions(ScheduledActionRepository repository, Clock clock) {
    this.repository = repository;
    this.clock = clock;
  }

  public Result execute(Request request) {
    if (request.legacyVersion().isPresent()) {
      OptionalLong stored = this.repository.lockSourceVersion(request.entryId());
      if (stored.isPresent() && stored.getAsLong() > request.legacyVersion().getAsLong()) {
        // a newer version was stored meanwhile
        return new Result(false, 0, 0, 0);
      }
    }
    Instant now = this.clock.instant();
    List<ScheduledAction> existing = new ArrayList<>(this.repository.getByEntry(request.entryId()));
    List<ScheduledAction> toAdd = new ArrayList<>();
    int kept = 0;
    for (ScheduledAction wanted : request.actions()) {
      ScheduledAction same =
          existing.stream().filter(wanted::hasSameContent).findFirst().orElse(null);
      if (same != null) {
        existing.remove(same);
        kept++;
      } else {
        toAdd.add(withStatus(wanted, now, request.stillQueued()));
      }
    }
    List<String> removed = existing.stream().flatMap(a -> a.id().stream()).toList();
    if (!removed.isEmpty()) {
      this.repository.remove(removed);
    }
    if (!toAdd.isEmpty()) {
      this.repository.create(toAdd);
    }
    request
        .legacyVersion()
        .ifPresent(v -> this.repository.storeSourceVersion(request.entryId(), v));
    return new Result(true, toAdd.size(), removed.size(), kept);
  }

  private static ScheduledAction withStatus(
      ScheduledAction action, Instant now, Predicate<ScheduledAction> stillQueued) {
    boolean pending = action.dueAt().isAfter(now) || stillQueued.test(action);
    return action.toBuilder()
        .id(null)
        .status(pending ? ActionStatus.PENDING : ActionStatus.DONE)
        .executedAt(null)
        .error(null)
        .build();
  }

  /**
   * The result.
   *
   * @param entryId the entry
   * @param legacyVersion the version of the article of the former world the actions came from; a
   *     newer stored version wins
   * @param actions the actions asked for
   * @param stillQueued whether the former scheduler still waits to run an action whose point in
   *     time has passed, e.g. because the server was down
   */
  public record Request(
      String entryId,
      OptionalLong legacyVersion,
      List<ScheduledAction> actions,
      Predicate<ScheduledAction> stillQueued) {

    public Request {
      Objects.requireNonNull(entryId, "entryId must not be null");
      Objects.requireNonNull(legacyVersion, "legacyVersion must not be null");
      Objects.requireNonNull(actions, "actions must not be null");
      Objects.requireNonNull(stillQueued, "stillQueued must not be null");
      actions = List.copyOf(actions);
    }

    /** A request without a former scheduler to ask. */
    public Request(String entryId, OptionalLong legacyVersion, List<ScheduledAction> actions) {
      this(entryId, legacyVersion, actions, a -> false);
    }
  }

  /**
   * The result.
   *
   * @param stored whether the actions were stored; {@code false} if a newer version was stored
   *     meanwhile
   */
  public record Result(boolean stored, int added, int removed, int kept) {}
}
