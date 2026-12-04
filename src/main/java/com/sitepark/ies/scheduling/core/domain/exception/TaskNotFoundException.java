package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** There is no task with the given id or key. */
public class TaskNotFoundException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public TaskNotFoundException(String message) {
    super(message);
  }
}
