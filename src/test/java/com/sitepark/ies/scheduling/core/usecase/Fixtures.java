package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskParameter;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.entity.ScheduledTask;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import com.sitepark.ies.scheduling.core.port.AccessControl;
import com.sitepark.ies.scheduling.core.port.NextRunCalculator;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.mockito.Mockito;

/** Builds the tasks and fakes that the tests of the admin use cases share. */
final class Fixtures {

  static final Instant NOW = Instant.parse("2026-12-04T10:00:00Z");
  static final Instant NEXT = Instant.parse("2026-12-04T10:10:00Z");
  static final Instant LATER = Instant.parse("2026-12-05T08:00:00Z");
  static final TaskTrigger.Cron CRON =
      new TaskTrigger.Cron("0 */10 * * * *", ZoneId.of("Europe/Berlin"));
  static final TaskTrigger.Once ONCE = new TaskTrigger.Once(LATER);

  /** The cron expression that the calculator rejects. */
  static final String BAD = "bad";

  private Fixtures() {}

  static ScheduledTask.Builder task(String id, String type, TaskTrigger trigger) {
    return ScheduledTask.builder().id(id).type(type).name("task " + id).trigger(trigger);
  }

  static AccessControl allowAll() {
    AccessControl access = Mockito.mock();
    Mockito.when(access.isTaskViewable()).thenReturn(true);
    Mockito.when(access.isTaskManageable()).thenReturn(true);
    Mockito.when(access.isTaskRunnable()).thenReturn(true);
    return access;
  }

  static AccessControl denyAll() {
    return Mockito.mock();
  }

  /** A calculator that knows the cron of the tests and rejects {@code bad}. */
  static NextRunCalculator calculator() {
    NextRunCalculator calculator = Mockito.mock();
    Mockito.when(calculator.next(Mockito.any(), Mockito.any()))
        .thenAnswer(
            invocation -> {
              TaskTrigger.Cron cron = invocation.getArgument(0);
              if (BAD.equals(cron.expression())) {
                throw new IllegalArgumentException("bad");
              }
              return Optional.of(NEXT);
            });
    return calculator;
  }

  /** A task type that does nothing. */
  static ScheduledTaskType type(String id) {
    return new ScheduledTaskType() {
      @Override
      public String id() {
        return id;
      }

      @Override
      public TaskResult run(TaskRunContext context) {
        return TaskResult.done(Map.of());
      }
    };
  }

  /** A task type that does nothing, with parameters, a default schedule and singleton or not. */
  static ScheduledTaskType type(
      String id,
      List<TaskParameter> parameters,
      boolean singleton,
      TaskTrigger.@Nullable Cron schedule) {
    return new ScheduledTaskType() {
      @Override
      public String id() {
        return id;
      }

      @Override
      public String name() {
        return "type " + id;
      }

      @Override
      public List<TaskParameter> parameters() {
        return parameters;
      }

      @Override
      public boolean singleton() {
        return singleton;
      }

      @Override
      public Optional<TaskTrigger.Cron> defaultSchedule() {
        return Optional.ofNullable(schedule);
      }

      @Override
      public TaskResult run(TaskRunContext context) {
        return TaskResult.done(Map.of());
      }
    };
  }
}
