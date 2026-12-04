package com.sitepark.ies.scheduling.core.api;

/** Why a task runs. */
public enum RunCause {
  /** Its point in time has come. */
  SCHEDULE,
  /** A missed point in time is made up for once, e.g. after the IES was stopped. */
  CATCH_UP,
  /** Someone started it by hand. */
  MANUAL
}
