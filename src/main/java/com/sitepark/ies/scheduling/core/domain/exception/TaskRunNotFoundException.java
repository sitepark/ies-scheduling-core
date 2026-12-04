package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** There is no running run with the given id on this instance. */
public class TaskRunNotFoundException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public TaskRunNotFoundException(String message) {
    super(message);
  }
}
