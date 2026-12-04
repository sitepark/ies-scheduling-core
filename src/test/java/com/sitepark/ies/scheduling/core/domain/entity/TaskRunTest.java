package com.sitepark.ies.scheduling.core.domain.entity;

import static org.assertj.core.api.Assertions.assertThat;

import com.sitepark.ies.scheduling.core.api.RunCause;
import com.sitepark.ies.scheduling.core.domain.value.RunState;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class TaskRunTest {

  private static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");

  @Test
  void aRunningRunHasNoEndAndNoError() {
    TaskRun run =
        new TaskRun(
            "r",
            "7",
            "t",
            "n",
            RunCause.SCHEDULE,
            null,
            NOW,
            null,
            RunState.RUNNING,
            Map.of(),
            null);

    assertThat(run.finishedAtIfAny()).as("no end").isEmpty();
    assertThat(run.errorIfAny()).as("no error").isEmpty();
  }

  @Test
  void aFailedRunHasItsEndAndError() {
    TaskRun run =
        new TaskRun(
            "r", "7", "t", "n", RunCause.MANUAL, "5", NOW, NOW, RunState.FAILED, Map.of(), "boom");

    assertThat(run.finishedAtIfAny()).as("end").contains(NOW);
    assertThat(run.errorIfAny()).as("error").contains("boom");
  }
}
