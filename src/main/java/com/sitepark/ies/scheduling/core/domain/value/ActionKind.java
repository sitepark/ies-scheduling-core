package com.sitepark.ies.scheduling.core.domain.value;

/** What a scheduled action does with its entry. */
public enum ActionKind {

  /** Publishes the entry in its channels. */
  PUBLISH,

  /** Withdraws the entry from its channels. */
  DEPUBLISH,

  /** Deletes the elements of the action, or the entry itself if it names none. */
  DELETE
}
