package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskException;
import com.sitepark.ies.scheduling.core.domain.value.NotificationChannel;
import com.sitepark.ies.scheduling.core.domain.value.NotificationTarget;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** Checks the notification of a task. */
final class NotificationCheck {

  /** The most recipients a task notifies. */
  static final int MAX_TARGETS = 20;

  /** The longest e-mail address, as SMTP allows it. */
  static final int MAX_EMAIL_LENGTH = 254;

  /** One {@code @}, no blanks, a dot in the domain: enough to catch typing errors. */
  private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");

  private NotificationCheck() {}

  /**
   * Checks the notification of a task.
   *
   * @param notification the notification, {@code null} for none
   * @throws InvalidTaskException if it has no recipient, too many or an invalid address
   */
  static void check(@Nullable TaskNotification notification) {
    if (notification == null) {
      return;
    }
    checkCount(notification);
    for (NotificationTarget target : notification.targets()) {
      if (target.channel() == NotificationChannel.EMAIL && !isEmail(target.address())) {
        throw new InvalidTaskException(
            "invalid notification: " + target.address() + " is not an e-mail address");
      }
    }
  }

  private static void checkCount(TaskNotification notification) {
    if (notification.targets().isEmpty()) {
      throw new InvalidTaskException("invalid notification: no recipient");
    }
    if (notification.targets().size() > MAX_TARGETS) {
      throw new InvalidTaskException(
          "invalid notification: at most " + MAX_TARGETS + " recipients");
    }
  }

  private static boolean isEmail(String address) {
    return address.length() <= MAX_EMAIL_LENGTH && EMAIL.matcher(address).matches();
  }
}
