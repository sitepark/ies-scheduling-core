package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskException;
import com.sitepark.ies.scheduling.core.domain.value.NotificationTarget;
import com.sitepark.ies.scheduling.core.domain.value.NotifyOn;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class NotificationCheckTest {

  private static TaskNotification to(String... addresses) {
    return new TaskNotification(
        NotifyOn.PROBLEMS, List.of(addresses).stream().map(NotificationTarget::email).toList());
  }

  @Test
  void noNotificationAndValidAddressesPass() {
    assertThatCode(() -> NotificationCheck.check(null)).doesNotThrowAnyException();
    assertThatCode(() -> NotificationCheck.check(to("ops@example.org", "a.b+c@sub.example.de")))
        .doesNotThrowAnyException();
  }

  @Test
  void aNotificationWithoutRecipientIsInvalid() {
    assertThatThrownBy(() -> NotificationCheck.check(to()))
        .isInstanceOf(InvalidTaskException.class)
        .hasMessage("invalid notification: no recipient");
  }

  @Test
  void anInvalidAddressIsNamed() {
    assertThatThrownBy(() -> NotificationCheck.check(to("ops@example.org", "ops example.org")))
        .isInstanceOf(InvalidTaskException.class)
        .hasMessage("invalid notification: ops example.org is not an e-mail address");
    assertThatThrownBy(() -> NotificationCheck.check(to("ops@localhost")))
        .isInstanceOf(InvalidTaskException.class);
  }

  @Test
  void tooManyRecipientsAreInvalid() {
    String[] many =
        IntStream.rangeClosed(0, NotificationCheck.MAX_TARGETS)
            .mapToObj(i -> "ops" + i + "@example.org")
            .toArray(String[]::new);
    assertThatThrownBy(() -> NotificationCheck.check(to(many)))
        .isInstanceOf(InvalidTaskException.class)
        .hasMessage("invalid notification: at most 20 recipients");
  }

  @Test
  void aRecipientCountsOnce() {
    TaskNotification notification = to("ops@example.org", "ops@example.org");
    assertThat(notification.targets()).hasSize(1);
  }
}
