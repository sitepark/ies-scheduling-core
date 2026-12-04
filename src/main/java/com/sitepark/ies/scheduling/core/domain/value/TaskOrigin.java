package com.sitepark.ies.scheduling.core.domain.value;

/** Where a task type comes from. */
public enum TaskOrigin {
  /** The IES itself. */
  SYSTEM,
  /** An extension, which registers its types while it runs. */
  EXTENSION,
  /** A module of the former world, by its schedule service. */
  MODULE
}
