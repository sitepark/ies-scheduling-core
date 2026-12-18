package com.sitepark.ies.scheduling.core.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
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

  @Test
  void theOutcomeFollowsTheStatusWithoutReport() {
    assertThat(TaskResult.done(Map.of()).outcome()).as("done").contains(TaskOutcome.OK);
    assertThat(TaskResult.failed("boom").outcome()).as("failed").contains(TaskOutcome.PROBLEMS);
    assertThat(TaskResult.canceled(Map.of()).outcome()).as("canceled").isEmpty();
    assertThat(TaskResult.skipped("off").outcome()).as("skipped").isEmpty();
  }

  @Test
  void theReportDecidesTheOutcomeUnlessTheRunFailed() {
    TaskReport warnings = TaskReport.of(TaskOutcome.WARNINGS);

    assertThat(TaskResult.done(Map.of()).withReport(warnings).outcome())
        .as("done with warnings")
        .contains(TaskOutcome.WARNINGS);
    assertThat(TaskResult.canceled(Map.of()).withReport(warnings).outcome())
        .as("canceled with warnings")
        .contains(TaskOutcome.WARNINGS);
    assertThat(TaskResult.failed("boom").withReport(TaskReport.of(TaskOutcome.OK)).outcome())
        .as("failed stays a problem")
        .contains(TaskOutcome.PROBLEMS);
  }

  @Test
  void withReportKeepsTheResult() {
    TaskResult result = TaskResult.done(Map.of("a", "1")).withReport(TaskReport.of(TaskOutcome.OK));

    assertThat(result.summary()).as("summary").containsEntry("a", "1");
    assertThat(result.reportIfAny()).as("report").isPresent();
    assertThat(new TaskResult(TaskResult.Status.DONE, Map.of(), null).reportIfAny())
        .as("no report")
        .isEmpty();
  }
}
