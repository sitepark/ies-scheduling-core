package com.sitepark.ies.scheduling.core.domain.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sitepark.ies.scheduling.core.domain.value.ActionKind;
import com.sitepark.ies.scheduling.core.domain.value.ActionStatus;
import com.sitepark.ies.scheduling.core.domain.value.LegacyCalendarEntry;
import com.sitepark.ies.scheduling.core.domain.value.LegacySource;
import java.time.Instant;
import java.util.List;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;

class ScheduledActionTest {

  private static final Instant DUE = Instant.parse("2027-06-29T22:00:00Z");

  static ScheduledAction depublish() {
    return ScheduledAction.builder()
        .entryId("100560100000019673")
        .kind(ActionKind.DEPUBLISH)
        .dueAt(DUE)
        .channels(List.of("55", "56"))
        .user("100560100000007145")
        .legacySource(
            new LegacySource(
                "publicationTo",
                null,
                0,
                0,
                "depublishTask",
                0,
                -1,
                null,
                new LegacyCalendarEntry(1814306400000L, 0, 0, false)))
        .build();
  }

  @Test
  void testEquals() {
    EqualsVerifier.forClass(ScheduledAction.class).verify();
  }

  @Test
  void aNewActionWaits() {
    assertThat(depublish().status())
        .as("an action should wait for its point in time unless told otherwise")
        .isEqualTo(ActionStatus.PENDING);
  }

  @Test
  void anActionWithoutPointInTimeIsRejected() {
    assertThatThrownBy(
            () -> ScheduledAction.builder().entryId("1").kind(ActionKind.PUBLISH).build())
        .as("an action needs its point in time")
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void toBuilderCopiesAllFields() {
    ScheduledAction done = depublish().toBuilder().status(ActionStatus.DONE).build();

    assertThat(done.toBuilder().status(ActionStatus.PENDING).build())
        .as("a copy with the status set back should equal the original")
        .isEqualTo(depublish());
  }

  @Test
  void theStateOfTheExecutionIsNoContent() {
    ScheduledAction executed =
        depublish().toBuilder()
            .id("7")
            .status(ActionStatus.DONE)
            .executedAt(DUE)
            .error("none")
            .build();

    assertThat(executed.hasSameContent(depublish()))
        .as("id, status, executedAt and error should not count as content")
        .isTrue();
  }

  @Test
  void anotherPointInTimeIsOtherContent() {
    ScheduledAction later = depublish().toBuilder().dueAt(DUE.plusSeconds(60)).build();

    assertThat(later.hasSameContent(depublish()))
        .as("another point in time should be another action")
        .isFalse();
  }

  @Test
  void isDueOnlyWhenWaitingAndItsTimeHasCome() {
    assertThat(
            List.of(
                depublish().isDue(DUE),
                depublish().isDue(DUE.minusSeconds(1)),
                depublish().toBuilder().status(ActionStatus.DONE).build().isDue(DUE)))
        .as("only a waiting action whose time has come should be due")
        .containsExactly(true, false, false);
  }
}
