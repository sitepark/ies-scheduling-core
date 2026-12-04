package com.sitepark.ies.scheduling.core.domain.exception;

import com.sitepark.ies.sharedkernel.domain.DomainException;
import java.io.Serial;

/** Entry actions belong to their article and cannot be managed here. */
public class EntryActionReadOnlyException extends DomainException {

  @Serial private static final long serialVersionUID = 1L;

  public EntryActionReadOnlyException(String message) {
    super(message);
  }
}
