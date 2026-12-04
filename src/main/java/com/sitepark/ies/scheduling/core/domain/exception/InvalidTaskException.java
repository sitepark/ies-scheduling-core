package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** A task misses a required value or has an invalid one. */
public class InvalidTaskException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public InvalidTaskException(String message) {
    super(message);
  }
}
