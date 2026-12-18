package com.sitepark.ies.scheduling.core.domain.value;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

/**
 * Whom a task tells about its runs, and about which.
 *
 * @param notifyOn which runs are notified
 * @param targets the recipients, each once
 */
public record TaskNotification(NotifyOn notifyOn, List<NotificationTarget> targets) {

  public TaskNotification {
    Objects.requireNonNull(notifyOn, "notifyOn is null");
    targets = List.copyOf(new LinkedHashSet<>(Objects.requireNonNull(targets, "targets is null")));
  }

  /** The recipients of a channel. */
  public List<NotificationTarget> targets(NotificationChannel channel) {
    return this.targets.stream().filter(target -> target.channel() == channel).toList();
  }
}
