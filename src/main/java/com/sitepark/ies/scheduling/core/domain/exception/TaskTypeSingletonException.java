package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** A task type has one task at most, and that task exists already. */
public class TaskTypeSingletonException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  private final String type;

  public TaskTypeSingletonException(String type) {
    super("there is a task of the type " + type + " already, and the type has one task at most");
    this.type = type;
  }

  /** The id of the type. */
  public String getType() {
    return this.type;
  }
}
