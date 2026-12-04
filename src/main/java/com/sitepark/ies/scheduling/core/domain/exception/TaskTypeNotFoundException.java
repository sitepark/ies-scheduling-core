package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** The task type is not registered. */
public class TaskTypeNotFoundException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public TaskTypeNotFoundException(String message) {
    super(message);
  }
}
