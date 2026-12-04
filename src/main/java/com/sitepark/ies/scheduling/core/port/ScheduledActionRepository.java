package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;

/** The stored scheduled actions and, per entry, the version of the former world they came from. */
public interface ScheduledActionRepository {

  /** The action with the given id, which is the id of its task. */
  Optional<ScheduledAction> get(String id);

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
}
