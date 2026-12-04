package com.sitepark.ies.scheduling.core.port;

import java.util.Optional;

/** The user that triggers an action. */
@SuppressWarnings("PMD.ImplicitFunctionalInterface")
public interface CurrentUser {

  /** The id of the user, empty if there is none. */
  Optional<String> userId();
}
