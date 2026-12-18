package com.sitepark.ies.scheduling.core.domain.value;

import java.util.Objects;

/**
 * A recipient of the notification of a task.
 *
 * @param channel the way the notification reaches the recipient
 * @param address the address in that channel, e.g. the e-mail address
 */
public record NotificationTarget(NotificationChannel channel, String address) {

  public NotificationTarget {
    Objects.requireNonNull(channel, "channel is null");
    Objects.requireNonNull(address, "address is null");
  }

  /** A recipient of an e-mail. */
  public static NotificationTarget email(String address) {
    return new NotificationTarget(NotificationChannel.EMAIL, address);
  }
}
