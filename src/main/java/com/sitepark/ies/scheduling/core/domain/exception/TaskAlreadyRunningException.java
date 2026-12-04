package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** The task runs already and cannot be started or removed. */
public class TaskAlreadyRunningException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public TaskAlreadyRunningException(String message) {
    super(message);
  }
}
