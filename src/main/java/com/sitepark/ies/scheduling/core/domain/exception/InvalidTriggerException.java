package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** The trigger of a task is invalid, e.g. a cron expression that does not parse. */
public class InvalidTriggerException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public InvalidTriggerException(String message) {
    super(message);
  }

  public InvalidTriggerException(String message, Throwable cause) {
    super(message, cause);
  }
}
