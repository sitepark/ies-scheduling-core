package com.sitepark.ies.scheduling.core.domain.value;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** A condition on tasks; conditions combine with and, or and not. */
public sealed interface ScheduledTaskFilter {

  /** All conditions hold. */
  record And(List<ScheduledTaskFilter> filters) implements ScheduledTaskFilter {
    public And {
      filters = List.copyOf(Objects.requireNonNull(filters, "filters is null"));
    }
  }

  /** At least one condition holds. */
  record Or(List<ScheduledTaskFilter> filters) implements ScheduledTaskFilter {
    public Or {
      filters = List.copyOf(Objects.requireNonNull(filters, "filters is null"));
    }
  }

  /** The condition does not hold. */
  record Not(ScheduledTaskFilter filter) implements ScheduledTaskFilter {
    public Not {
      Objects.requireNonNull(filter, "filter is null");
    }
  }

  /** The task is of one of the types. */
  record Types(Set<String> types) implements ScheduledTaskFilter {
    public Types {
      types = Set.copyOf(Objects.requireNonNull(types, "types is null"));
    }
  }

  /** The task has the key. */
  record Key(String key) implements ScheduledTaskFilter {
    public Key {
      Objects.requireNonNull(key, "key is null");
    }
  }

  /** The task has the kind of trigger. */
  record Trigger(TriggerKind kind) implements ScheduledTaskFilter {
    public Trigger {
      Objects.requireNonNull(kind, "kind is null");
    }
  }

  /** The task is enabled or disabled. */
  record Enabled(boolean enabled) implements ScheduledTaskFilter {}

  /** The task has one of the statuses. */
  record Statuses(Set<TaskStatus> statuses) implements ScheduledTaskFilter {
    public Statuses {
      statuses = Set.copyOf(Objects.requireNonNull(statuses, "statuses is null"));
    }
  }

  /** The task refers to the subject. */
  record Subject(TaskSubject subject) implements ScheduledTaskFilter {
    public Subject {
      Objects.requireNonNull(subject, "subject is null");
    }
  }

  /** The next run lies in the range; a missing bound is open, the lower one is inclusive. */
  record NextRun(@Nullable Instant from, @Nullable Instant to) implements ScheduledTaskFilter {}

  /** The task was created by the user. */
  record CreatedBy(String userId) implements ScheduledTaskFilter {
    public CreatedBy {
      Objects.requireNonNull(userId, "userId is null");
    }
  }

  /** The name contains the text, ignoring case. */
  record NameContains(String text) implements ScheduledTaskFilter {
    public NameContains {
      Objects.requireNonNull(text, "text is null");
    }
  }
}
