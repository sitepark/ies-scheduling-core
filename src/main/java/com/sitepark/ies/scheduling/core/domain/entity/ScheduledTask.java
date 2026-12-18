package com.sitepark.ies.scheduling.core.domain.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.sitepark.ies.scheduling.core.domain.value.Misfire;
import com.sitepark.ies.scheduling.core.domain.value.TaskNotification;
import com.sitepark.ies.scheduling.core.domain.value.TaskResultStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskStatus;
import com.sitepark.ies.scheduling.core.domain.value.TaskSubject;
import com.sitepark.ies.scheduling.core.domain.value.TaskTrigger;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * A task that runs at a point in time or repeatedly: the unit of the central scheduling. What it
 * does is defined by its type; the parameters are validated against the schema of that type.
 */
@SuppressWarnings({"PMD.TooManyMethods", "PMD.AvoidFieldNameMatchingMethodName", "PMD.DataClass"})
public final class ScheduledTask {

  private final @Nullable String id;
  private final @Nullable String key;
  private final String type;
  private final String name;
  private final TaskTrigger trigger;
  private final boolean enabled;
  private final Map<String, Object> parameters;
  private final Misfire misfire;
  private final @Nullable TaskSubject subject;
  private final @Nullable String createdBy;
  private final TaskStatus status;
  private final @Nullable Instant nextRun;
  private final @Nullable Instant lastRunAt;
  private final @Nullable TaskResultStatus lastResult;
  private final @Nullable String lastError;
  private final @Nullable TaskNotification notification;

  private ScheduledTask(Builder builder) {
    this.id = builder.id;
    this.key = builder.key;
    this.type = Objects.requireNonNull(builder.type, "type is null");
    this.name = Objects.requireNonNull(builder.name, "name is null");
    this.trigger = Objects.requireNonNull(builder.trigger, "trigger is null");
    this.enabled = builder.enabled;
    this.parameters = Map.copyOf(builder.parameters);
    this.misfire = builder.misfire;
    this.subject = builder.subject;
    this.createdBy = builder.createdBy;
    this.status = builder.status;
    this.nextRun = builder.nextRun;
    this.lastRunAt = builder.lastRunAt;
    this.lastResult = builder.lastResult;
    this.lastError = builder.lastError;
    this.notification = builder.notification;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return new Builder(this);
  }

  /** The id, empty until the task is stored. */
  @JsonProperty
  public Optional<String> id() {
    return Optional.ofNullable(this.id);
  }

  /** A stable key of well-known tasks, e.g. {@code publisher.link-checker}; such a task cannot be removed. */
  @JsonProperty
  public Optional<String> key() {
    return Optional.ofNullable(this.key);
  }

  @JsonProperty
  public String type() {
    return this.type;
  }

  @JsonProperty
  public String name() {
    return this.name;
  }

  @JsonProperty
  public TaskTrigger trigger() {
    return this.trigger;
  }

  @JsonProperty
  public boolean enabled() {
    return this.enabled;
  }

  @JsonProperty
  public Map<String, Object> parameters() {
    return this.parameters;
  }

  @JsonProperty
  public Misfire misfire() {
    return this.misfire;
  }

  /** What the task refers to, if anything. */
  @JsonProperty
  public Optional<TaskSubject> subject() {
    return Optional.ofNullable(this.subject);
  }

  /** The user that created the task, empty for tasks of the system. */
  @JsonProperty
  public Optional<String> createdBy() {
    return Optional.ofNullable(this.createdBy);
  }

  @JsonProperty
  public TaskStatus status() {
    return this.status;
  }

  /** The next point in time the task is due, empty if it is not due any more. */
  @JsonProperty
  public Optional<Instant> nextRun() {
    return Optional.ofNullable(this.nextRun);
  }

  /** When the task ran the last time. */
  @JsonProperty
  public Optional<Instant> lastRunAt() {
    return Optional.ofNullable(this.lastRunAt);
  }

  /** How the last run ended. */
  @JsonProperty
  public Optional<TaskResultStatus> lastResult() {
    return Optional.ofNullable(this.lastResult);
  }

  /** The error of the last run, if it failed. */
  @JsonProperty
  public Optional<String> lastError() {
    return Optional.ofNullable(this.lastError);
  }

  /** Whom the task tells about its runs, empty for nobody. */
  @JsonProperty
  public Optional<TaskNotification> notification() {
    return Optional.ofNullable(this.notification);
  }

  /** Whether the task is repeated. */
  public boolean isRecurring() {
    return this.trigger instanceof TaskTrigger.Cron;
  }

  /** Whether the task is enabled, waits and its next run has come. */
  public boolean isDue(Instant now) {
    return this.enabled
        && this.status == TaskStatus.PENDING
        && this.nextRun != null
        && !this.nextRun.isAfter(now);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        this.id,
        this.key,
        this.type,
        this.name,
        this.trigger,
        this.enabled,
        this.parameters,
        this.misfire,
        this.subject,
        this.createdBy,
        this.status,
        this.nextRun,
        this.lastRunAt,
        this.lastResult,
        this.lastError,
        this.notification);
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof ScheduledTask other)) {
      return false;
    }
    return Objects.equals(this.id, other.id)
        && Objects.equals(this.key, other.key)
        && Objects.equals(this.type, other.type)
        && Objects.equals(this.name, other.name)
        && Objects.equals(this.trigger, other.trigger)
        && this.enabled == other.enabled
        && Objects.equals(this.parameters, other.parameters)
        && Objects.equals(this.misfire, other.misfire)
        && Objects.equals(this.subject, other.subject)
        && Objects.equals(this.createdBy, other.createdBy)
        && Objects.equals(this.status, other.status)
        && Objects.equals(this.nextRun, other.nextRun)
        && Objects.equals(this.lastRunAt, other.lastRunAt)
        && Objects.equals(this.lastResult, other.lastResult)
        && Objects.equals(this.lastError, other.lastError)
        && Objects.equals(this.notification, other.notification);
  }

  @Override
  public String toString() {
    return "ScheduledTask{"
        + "id="
        + this.id
        + ", key="
        + this.key
        + ", type="
        + this.type
        + ", name="
        + this.name
        + ", trigger="
        + this.trigger
        + ", enabled="
        + this.enabled
        + ", parameters="
        + this.parameters
        + ", misfire="
        + this.misfire
        + ", subject="
        + this.subject
        + ", createdBy="
        + this.createdBy
        + ", status="
        + this.status
        + ", nextRun="
        + this.nextRun
        + ", lastRunAt="
        + this.lastRunAt
        + ", lastResult="
        + this.lastResult
        + ", lastError="
        + this.lastError
        + ", notification="
        + this.notification
        + "}";
  }

  @SuppressWarnings({"PMD.TooManyMethods", "PMD.TooManyFields"})
  public static final class Builder {

    private @Nullable String id;
    private @Nullable String key;
    private @Nullable String type;
    private @Nullable String name;
    private @Nullable TaskTrigger trigger;
    private boolean enabled = true;
    private Map<String, Object> parameters = Map.of();
    private Misfire misfire = Misfire.SKIP;
    private @Nullable TaskSubject subject;
    private @Nullable String createdBy;
    private TaskStatus status = TaskStatus.PENDING;
    private @Nullable Instant nextRun;
    private @Nullable Instant lastRunAt;
    private @Nullable TaskResultStatus lastResult;
    private @Nullable String lastError;
    private @Nullable TaskNotification notification;

    private Builder() {}

    private Builder(ScheduledTask task) {
      this.id = task.id;
      this.key = task.key;
      this.type = task.type;
      this.name = task.name;
      this.trigger = task.trigger;
      this.enabled = task.enabled;
      this.parameters = task.parameters;
      this.misfire = task.misfire;
      this.subject = task.subject;
      this.createdBy = task.createdBy;
      this.status = task.status;
      this.nextRun = task.nextRun;
      this.lastRunAt = task.lastRunAt;
      this.lastResult = task.lastResult;
      this.lastError = task.lastError;
      this.notification = task.notification;
    }

    public Builder id(@Nullable String id) {
      this.id = id;
      return this;
    }

    public Builder key(@Nullable String key) {
      this.key = key;
      return this;
    }

    public Builder type(String type) {
      this.type = Objects.requireNonNull(type, "type must not be null");
      return this;
    }

    public Builder name(String name) {
      this.name = Objects.requireNonNull(name, "name must not be null");
      return this;
    }

    public Builder trigger(TaskTrigger trigger) {
      this.trigger = Objects.requireNonNull(trigger, "trigger must not be null");
      return this;
    }

    public Builder enabled(boolean enabled) {
      this.enabled = enabled;
      return this;
    }

    public Builder parameters(Map<String, Object> parameters) {
      this.parameters =
          Map.copyOf(Objects.requireNonNull(parameters, "parameters must not be null"));
      return this;
    }

    public Builder misfire(Misfire misfire) {
      this.misfire = Objects.requireNonNull(misfire, "misfire must not be null");
      return this;
    }

    public Builder subject(@Nullable TaskSubject subject) {
      this.subject = subject;
      return this;
    }

    public Builder createdBy(@Nullable String createdBy) {
      this.createdBy = createdBy;
      return this;
    }

    public Builder status(TaskStatus status) {
      this.status = Objects.requireNonNull(status, "status must not be null");
      return this;
    }

    public Builder nextRun(@Nullable Instant nextRun) {
      this.nextRun = nextRun;
      return this;
    }

    public Builder lastRunAt(@Nullable Instant lastRunAt) {
      this.lastRunAt = lastRunAt;
      return this;
    }

    public Builder lastResult(@Nullable TaskResultStatus lastResult) {
      this.lastResult = lastResult;
      return this;
    }

    public Builder lastError(@Nullable String lastError) {
      this.lastError = lastError;
      return this;
    }

    public Builder notification(@Nullable TaskNotification notification) {
      this.notification = notification;
      return this;
    }

    public ScheduledTask build() {
      return new ScheduledTask(this);
    }
  }
}
