package com.sitepark.ies.scheduling.core.domain.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sitepark.ies.scheduling.core.domain.value.Misfire;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskSubject;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Map;
import nl.jqno.equalsverifier.EqualsVerifier;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class ScheduledTaskTest {

  private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

  private static ScheduledTask.Builder cron() {
    return ScheduledTask.builder()
        .type("system.recycle-bin")
        .name("Recycle bin")
        .trigger(new TaskTrigger.Cron("0 0 22 * * SAT", ZoneId.of("Europe/Berlin")));
  }

  @Test
  void testEquals() {
    EqualsVerifier.forClass(ScheduledTask.class).verify();
  }

  @Test
  void aNewTaskIsEnabledAndWaits() {
    ScheduledTask task = cron().build();

    assertThat(task.enabled()).as("a task should be enabled unless told otherwise").isTrue();
    assertThat(task.status()).as("a task should wait").isEqualTo(TaskStatus.PENDING);
    assertThat(task.misfire()).as("a missed date is skipped by default").isEqualTo(Misfire.SKIP);
    assertThat(task.parameters()).as("no parameters by default").isEmpty();
  }

  @Test
  void aTaskWithoutTriggerIsRejected() {
    assertThatThrownBy(() -> ScheduledTask.builder().type("t").name("n").build())
        .as("a task needs its trigger")
        .isInstanceOf(NullPointerException.class);
  }

  @Test
  void toBuilderCopiesAllFields() {
    ScheduledTask task =
        cron()
            .id("3")
            .key("system.recycle-bin")
            .parameters(Map.of("expiresAfterMonth", 120))
            .subject(new TaskSubject("entry", 7))
            .createdBy("1")
            .nextRun(NOW)
            .lastRunAt(NOW.minusSeconds(60))
            .lastResult(TaskResultStatus.FAILED)
            .lastError("boom")
            .build();

    assertThat(task.toBuilder().build()).as("the copy should be equal").isEqualTo(task);
    assertThat(task.toString()).as("the string should show the key").contains("system.recycle-bin");
    assertThat(task.id()).as("the id").hasValue("3");
    assertThat(task.lastResult()).as("the last result").hasValue(TaskResultStatus.FAILED);
  }

  @Test
  void aCronTaskIsRecurring() {
    assertThat(cron().build().isRecurring()).as("cron repeats").isTrue();
    assertThat(cron().trigger(new TaskTrigger.Once(NOW)).build().isRecurring())
        .as("once does not repeat")
        .isFalse();
  }

  @Test
  void aTaskIsDueWhenEnabledWaitingAndItsTimeHasCome() {
    ScheduledTask due = cron().nextRun(NOW).build();

    assertThat(due.isDue(NOW)).as("due at its time").isTrue();
    assertThat(due.isDue(NOW.minusSeconds(1))).as("not yet due").isFalse();
    assertThat(due.toBuilder().enabled(false).build().isDue(NOW)).as("disabled").isFalse();
    assertThat(due.toBuilder().status(TaskStatus.RUNNING).build().isDue(NOW))
        .as("running")
        .isFalse();
    assertThat(cron().build().isDue(NOW)).as("without next run").isFalse();
  }

  @Test
  void valueTypesRejectNull() {
    assertThatThrownBy(() -> new TaskSubject(null, 1)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> new TaskTrigger.Once(null)).isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> new TaskTrigger.Cron(null, ZoneId.of("UTC")))
        .isInstanceOf(NullPointerException.class);
    assertThatThrownBy(() -> new TaskTrigger.Cron("* * * * * *", null))
        .isInstanceOf(NullPointerException.class);
  }
}
