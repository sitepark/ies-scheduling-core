package com.sitepark.ies.scheduling.core.api;

/** How the scheduling runs a task of a type. */
public enum RunMode {
  /** Directly, for a short run without progress, e.g. the scheduled action of an entry. */
  INLINE,
  /**
   * As a background execution of the IES, which shows its progress and can be canceled, e.g. an
   * import.
   */
  BACKGROUND
}
