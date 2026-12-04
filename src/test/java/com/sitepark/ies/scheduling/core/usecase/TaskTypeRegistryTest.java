package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sitepark.ies.scheduling.core.api.ScheduledTaskType;
import com.sitepark.ies.scheduling.core.api.TaskResult;
import com.sitepark.ies.scheduling.core.api.TaskRunContext;
import com.sitepark.ies.scheduling.core.domain.value.RegisteredTaskType;
import com.sitepark.ies.scheduling.core.domain.value.TaskOrigin;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class TaskTypeRegistryTest {

  private static ScheduledTaskType type(String id) {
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

  @Test
  void theGivenTypesAreKnownOrderedById() {
    ScheduledTaskType b = type("b");
    ScheduledTaskType a = type("a");

    TaskTypeRegistry registry = new TaskTypeRegistry(Set.of(b, a));

    assertThat(registry.getAll())
        .as("ordered by id, of the system")
        .containsExactly(
            new RegisteredTaskType(a, TaskOrigin.SYSTEM),
            new RegisteredTaskType(b, TaskOrigin.SYSTEM));
    assertThat(registry.get("a")).as("found by id").contains(a);
  }

  @Test
  void aSecondTypeWithTheSameIdIsRejected() {
    TaskTypeRegistry registry = new TaskTypeRegistry(Set.of(type("a")));

    assertThatThrownBy(() -> registry.register(type("a"), TaskOrigin.EXTENSION))
        .as("ids are unique")
        .isInstanceOf(IllegalStateException.class);
  }

  @Test
  void registeringTheSameTypeAgainIsAccepted() {
    ScheduledTaskType a = type("a");
    TaskTypeRegistry registry = new TaskTypeRegistry(Set.of(a));

    registry.register(a, TaskOrigin.EXTENSION);

    assertThat(registry.getAll())
        .as("still one, with its first origin")
        .containsExactly(new RegisteredTaskType(a, TaskOrigin.SYSTEM));
  }

  @Test
  void anUnregisteredTypeIsGone() {
    ScheduledTaskType a = type("a");
    TaskTypeRegistry registry = new TaskTypeRegistry(Set.of(a));

    registry.unregister(type("a"));
    assertThat(registry.get("a")).as("another instance does not remove it").contains(a);

    registry.unregister(a);
    assertThat(registry.get("a")).as("removed").isEmpty();
  }

  @Test
  void aRegisteredTypeKeepsItsOrigin() {
    TaskTypeRegistry registry = new TaskTypeRegistry(Set.of());
    ScheduledTaskType a = type("a");

    RegisteredTaskType registered = registry.register(a, TaskOrigin.EXTENSION);

    assertThat(registered)
        .as("returned")
        .isEqualTo(new RegisteredTaskType(a, TaskOrigin.EXTENSION));
    assertThat(registry.getRegistered("a")).as("found").contains(registered);
  }
}
