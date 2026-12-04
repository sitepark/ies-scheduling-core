package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** A task of the system, which has a key, cannot be removed. */
public class SystemTaskNotRemovableException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public SystemTaskNotRemovableException(String message) {
    super(message);
  }
}
