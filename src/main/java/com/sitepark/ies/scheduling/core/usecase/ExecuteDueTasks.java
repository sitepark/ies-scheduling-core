package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.port.ScheduledTaskRepository;
import jakarta.inject.Inject;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Runs the tasks whose point in time has come. It is called once a minute and holds the claims of
 * the runs it started.
 *
 * <ul>
 *   <li>Each task is claimed atomically, so that two schedulers on one database never run it both,
 *       and a task never runs twice at the same time.
 *   <li>Each claimed task runs as a job of its own on the given executor, so that a long run does
 *       not hold up the others.
 *   <li>The claims of the running tasks get a heartbeat on every call. A claim without a heartbeat
 *       for {@link #STALE_HEARTBEAT} (e.g. after a crash) is put back and runs again.
 *   <li>A one-time task ends done or failed. A recurring task waits for its next point in time
 *       again; a point in time that passed while it ran is noted as skipped.
 *   <li>A recurring task that missed its point in time by more than {@link TaskRunner#MISFIRE_GRACE} (e.g.
 *       while the IES was stopped) is skipped or runs once, as its misfire says. A one-time task
 *       always runs, however late.
 * </ul>
 *
 * <p>There is no automatic retry of a failed task.
 */
@SuppressWarnings("PMD.AvoidCatchingGenericException")
public final class ExecuteDueTasks {

  private static final Logger LOGGER = LogManager.getLogger();

  /** After this time without a heartbeat a running task counts as left behind. */
  static final Duration STALE_HEARTBEAT = Duration.ofMinutes(5);

  /** The number of tasks claimed at once. */
  static final int BATCH = 100;

  private final ScheduledTaskRepository repository;
  private final TaskRunner runner;
  private final Clock clock;

  @Inject
  public ExecuteDueTasks(ScheduledTaskRepository repository, TaskRunner runner, Clock clock) {
    this.repository = repository;
    this.runner = runner;
    this.clock = clock;
  }

  /**
   * Renews the heartbeat of the own running tasks, puts left-behind ones back and starts the due
   * ones.
   *
   * @param executor runs each claimed task
   * @return what the call did
   */
  public Result execute(Executor executor) {
    Instant now = this.clock.instant();
    Set<String> tokens = this.runner.tokens();
    if (!tokens.isEmpty()) {
      this.repository.heartbeat(tokens, now);
    }
    int released = this.repository.releaseStaleClaims(now.minus(STALE_HEARTBEAT));
    int started = 0;
    int claimed;
    do {
      String token = UUID.randomUUID().toString();
      claimed = this.repository.claimDue(now, token, BATCH);
      List<ScheduledTask> tasks = claimed == 0 ? List.of() : this.repository.getClaimed(token);
      if (!tasks.isEmpty()) {
        this.runner.track(token, tasks.size());
      }
      for (ScheduledTask task : tasks) {
        String id = task.id().orElse("?");
        try {
          executor.execute(() -> this.runClaimed(task, token));
          started++;
        } catch (RuntimeException e) {
          // the claim stays without heartbeat and is put back later
          LOGGER.error("task {} could not be started", id, e);
          this.runner.release(token);
        }
      }
    } while (claimed == BATCH);
    return new Result(started, released);
  }

  /** The number of the own tasks that are running. */
  public int running() {
    return this.runner.running();
  }

  private void runClaimed(ScheduledTask task, String token) {
    try {
      this.runner.runScheduled(task);
    } catch (RuntimeException e) {
      String id = task.id().orElse("?");
      LOGGER.error("task {} could not be ended", id, e);
    } finally {
      this.runner.release(token);
    }
  }

  /**
   * What one call did.
   *
   * @param started the tasks claimed and started
   * @param released the left-behind claims put back
   */
  public record Result(int started, int released) {}
}
