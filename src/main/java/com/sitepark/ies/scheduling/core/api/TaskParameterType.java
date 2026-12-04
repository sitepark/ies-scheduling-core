package com.sitepark.ies.scheduling.core.api;

/** The kind of value a parameter of a task type takes. */
public enum TaskParameterType {
  /** Any text. */
  STRING,
  /** A whole number. */
  INT,
  /** {@code true} or {@code false}. */
  BOOL,
  /** One of the options of the parameter. */
  ENUM,
  /**
   * The name of a secret in the configuration or the secret store, e.g. the password of a source;
   * never the secret itself.
   */
  SECRET_REF,
  /** The id of an entry. */
  ENTRY
}
