package com.sitepark.ies.scheduling.core.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

class TaskResultTest {

  @Test
  void aDoneResultHasNoError() {
    TaskResult result = TaskResult.done(Map.of("imported", "3"));

    assertThat(result.errorIfAny()).as("no error").isEmpty();
  }

  @Test
  void aFailedResultHasItsError() {
    assertThat(TaskResult.failed("boom").errorIfAny()).as("error").contains("boom");
  }

  @Test
  void aSkippedResultHasItsReason() {
    assertThat(TaskResult.skipped("switched off"))
        .as("skipped with its reason")
        .isEqualTo(new TaskResult(TaskResult.Status.SKIPPED, Map.of(), "switched off"));
  }

  @Test
  void theSummaryIsCopied() {
    Map<String, String> summary = new ConcurrentHashMap<>();
    TaskResult result = TaskResult.done(summary);
    summary.put("late", "1");

    assertThat(result.summary()).as("not changed afterwards").isEmpty();
  }
}
