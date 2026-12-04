package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

/** The stored scheduled actions and, per entry, the version of the former world they came from. */
public interface ScheduledActionRepository {

  /** The actions of an entry, ordered by point in time. */
  List<ScheduledAction> getByEntry(String entryId);

  /** Stores new actions; their ids are generated. */
  void create(List<ScheduledAction> actions);

  /** Removes actions by their ids. */
  void remove(List<String> ids);

  /** Removes all actions of an entry and its source version. */
  void removeByEntry(String entryId);

  /** The version of the former world the actions of an entry came from, if any. */
  OptionalLong getSourceVersion(String entryId);

  /**
   * Locks the source version of an entry for the running transaction.
   *
   * @return the version of the former world the actions came from, empty if the entry has none
   */
  OptionalLong lockSourceVersion(String entryId);

  /** Stores the version of the former world the actions of an entry came from. */
  void storeSourceVersion(String entryId, long legacyVersion);

  /** The source versions of all entries, by entry id. */
  Map<String, Long> getSourceVersions();

  /**
   * Claims pending actions that are due: they become running and get the token.
   *
   * @return the number of claimed actions
   */
  int claimDue(Instant now, String token, int limit);

  /** The actions claimed with a token. */
  List<ScheduledAction> getClaimed(String token);

  /**
   * Puts actions back that were claimed before a point in time and are still running, e.g. after
   * a crash.
   *
   * @return the number of released actions
   */
  int releaseStaleClaims(Instant claimedBefore);

  /** Marks an action as executed. */
  void markDone(String id, Instant executedAt);

  /** Marks an action as failed. */
  void markFailed(String id, Instant at, String error);
}
