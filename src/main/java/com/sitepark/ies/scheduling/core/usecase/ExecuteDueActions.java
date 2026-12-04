package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.port.ExecutionHandover;
import com.sitepark.ies.scheduling.core.port.ScheduledActionExecutor;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Executes the actions whose point in time has come. Each action is claimed atomically, so that
 * two schedulers on one database never run it both. An action whose claim is older than {@link
 * #STALE_CLAIM} (e.g. after a crash) is put back and runs again; publishing and deleting are
 * harmless to repeat. There is no automatic retry of a failed action, as in the former world.
 */
@SuppressWarnings("PMD.AvoidCatchingGenericException")
public final class ExecuteDueActions {

  private static final Logger LOGGER = LogManager.getLogger();

  /** After this time a running action counts as left behind. */
  static final Duration STALE_CLAIM = Duration.ofMinutes(15);

  /** The number of actions claimed at once. */
  static final int BATCH = 100;

  private final ScheduledActionRepository repository;
  private final ScheduledActionExecutor executor;
  private final ExecutionHandover handover;
  private final Clock clock;

  @Inject
  public ExecuteDueActions(
      ScheduledActionRepository repository,
      ScheduledActionExecutor executor,
      ExecutionHandover handover,
      Clock clock) {
    this.repository = repository;
    this.executor = executor;
    this.handover = handover;
    this.clock = clock;
  }

  public Result execute() {
    Instant now = this.clock.instant();
    int released = this.repository.releaseStaleClaims(now.minus(STALE_CLAIM));
    int executed = 0;
    int skipped = 0;
    int failed = 0;
    int claimed;
    do {
      String token = UUID.randomUUID().toString();
      claimed = this.repository.claimDue(now, token, BATCH);
      for (ScheduledAction action : this.repository.getClaimed(token)) {
        String id = action.id().orElseThrow();
        if (!this.handover.stillQueued(action)) {
          // the scheduler of the former world has run it already
          this.repository.markDone(id, now);
          skipped++;
          continue;
        }
        try {
          this.executor.execute(action);
          this.repository.markDone(id, this.clock.instant());
          this.handover.executed(action);
          executed++;
        } catch (Exception e) {
          LOGGER.warn("scheduled action {} failed", action, e);
          this.repository.markFailed(id, this.clock.instant(), String.valueOf(e.getMessage()));
          failed++;
        }
      }
    } while (claimed == BATCH);
    return new Result(executed, skipped, failed, released);
  }

  /**
   * The outcome of one run.
   *
   * @param executed the actions executed
   * @param skipped the actions the former world had run already
   * @param failed the actions that failed
   * @param released the left-behind claims put back
   */
  public record Result(int executed, int skipped, int failed, int released) {}
}
