package com.sitepark.ies.scheduling.core.domain.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.sitepark.ies.scheduling.core.domain.value.ActionKind;
import com.sitepark.ies.scheduling.core.domain.value.ActionStatus;
import com.sitepark.ies.scheduling.core.domain.value.LegacySource;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * An action on an entry at a concrete point in time: publish, depublish or delete. There are no
 * repetitions (decision of 2026-11-10).
 */
@SuppressWarnings({"PMD.TooManyMethods", "PMD.AvoidFieldNameMatchingMethodName"})
public final class ScheduledAction {

  private final @Nullable String id;
  private final String entryId;
  private final ActionKind kind;
  private final Instant dueAt;
  private final List<String> channels;
  private final @Nullable String user;
  private final List<String> elements;
  private final ActionStatus status;
  private final @Nullable Instant executedAt;
  private final @Nullable String error;
  private final @Nullable LegacySource legacySource;

  private ScheduledAction(Builder builder) {
    this.id = builder.id;
    this.entryId = Objects.requireNonNull(builder.entryId, "entryId is null");
    this.kind = Objects.requireNonNull(builder.kind, "kind is null");
    this.dueAt = Objects.requireNonNull(builder.dueAt, "dueAt is null");
    this.channels = builder.channels;
    this.user = builder.user;
    this.elements = builder.elements;
    this.status = Objects.requireNonNull(builder.status, "status is null");
    this.executedAt = builder.executedAt;
    this.error = builder.error;
    this.legacySource = builder.legacySource;
  }

  public static Builder builder() {
    return new Builder();
  }

  public Builder toBuilder() {
    return new Builder(this);
  }

  /** The id, empty until the action is stored. */
  @JsonProperty
  public Optional<String> id() {
    return Optional.ofNullable(this.id);
  }

  @JsonProperty
  public String entryId() {
    return this.entryId;
  }

  @JsonProperty
  public ActionKind kind() {
    return this.kind;
  }

  @JsonProperty
  public Instant dueAt() {
    return this.dueAt;
  }

  /** The channels to publish in or withdraw from (the former publishers, e.g. {@code 55}). */
  @JsonProperty
  public List<String> channels() {
    return this.channels;
  }

  /** The user the action acts as, if any. */
  @JsonProperty
  public Optional<String> user() {
    return Optional.ofNullable(this.user);
  }

  /** The elements to delete; empty means the entry itself. */
  @JsonProperty
  public List<String> elements() {
    return this.elements;
  }

  @JsonProperty
  public ActionStatus status() {
    return this.status;
  }

  @JsonProperty
  public Optional<Instant> executedAt() {
    return Optional.ofNullable(this.executedAt);
  }

  @JsonProperty
  public Optional<String> error() {
    return Optional.ofNullable(this.error);
  }

  /** Where the action came from in the content of an article of the former world, if it did. */
  @JsonProperty
  public Optional<LegacySource> legacySource() {
    return Optional.ofNullable(this.legacySource);
  }

  /**
   * Whether the other action asks for the same: everything but the id and the state of the
   * execution (status, executedAt, error).
   */
  public boolean hasSameContent(ScheduledAction other) {
    return Objects.equals(this.entryId, other.entryId)
        && this.kind == other.kind
        && Objects.equals(this.dueAt, other.dueAt)
        && Objects.equals(this.channels, other.channels)
        && Objects.equals(this.user, other.user)
        && Objects.equals(this.elements, other.elements)
        && Objects.equals(this.legacySource, other.legacySource);
  }

  /** Whether the action waits and its point in time has come. */
  public boolean isDue(Instant now) {
    return this.status == ActionStatus.PENDING && !this.dueAt.isAfter(now);
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        this.id,
        this.entryId,
        this.kind,
        this.dueAt,
        this.channels,
        this.user,
        this.elements,
        this.status,
        this.executedAt,
        this.error,
        this.legacySource);
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof ScheduledAction that
        && Objects.equals(this.id, that.id)
        && Objects.equals(this.entryId, that.entryId)
        && this.kind == that.kind
        && Objects.equals(this.dueAt, that.dueAt)
        && Objects.equals(this.channels, that.channels)
        && Objects.equals(this.user, that.user)
        && Objects.equals(this.elements, that.elements)
        && this.status == that.status
        && Objects.equals(this.executedAt, that.executedAt)
        && Objects.equals(this.error, that.error)
        && Objects.equals(this.legacySource, that.legacySource);
  }

  @Override
  public String toString() {
    return "ScheduledAction{id="
        + this.id
        + ", entryId="
        + this.entryId
        + ", kind="
        + this.kind
        + ", dueAt="
        + this.dueAt
        + ", channels="
        + this.channels
        + ", user="
        + this.user
        + ", elements="
        + this.elements
        + ", status="
        + this.status
        + ", executedAt="
        + this.executedAt
        + ", error="
        + this.error
        + ", legacySource="
        + this.legacySource
        + "}";
  }

  @SuppressWarnings("PMD.TooManyMethods")
  public static final class Builder {

    private @Nullable String id;
    private @Nullable String entryId;
    private @Nullable ActionKind kind;
    private @Nullable Instant dueAt;
    private List<String> channels = List.of();
    private @Nullable String user;
    private List<String> elements = List.of();
    private ActionStatus status = ActionStatus.PENDING;
    private @Nullable Instant executedAt;
    private @Nullable String error;
    private @Nullable LegacySource legacySource;

    private Builder() {}

    private Builder(ScheduledAction action) {
      this.id = action.id;
      this.entryId = action.entryId;
      this.kind = action.kind;
      this.dueAt = action.dueAt;
      this.channels = action.channels;
      this.user = action.user;
      this.elements = action.elements;
      this.status = action.status;
      this.executedAt = action.executedAt;
      this.error = action.error;
      this.legacySource = action.legacySource;
    }

    public Builder id(@Nullable String id) {
      this.id = id;
      return this;
    }

    public Builder entryId(String entryId) {
      this.entryId = Objects.requireNonNull(entryId, "entryId must not be null");
      return this;
    }

    public Builder kind(ActionKind kind) {
      this.kind = Objects.requireNonNull(kind, "kind must not be null");
      return this;
    }

    public Builder dueAt(Instant dueAt) {
      this.dueAt = Objects.requireNonNull(dueAt, "dueAt must not be null");
      return this;
    }

    public Builder channels(List<String> channels) {
      Objects.requireNonNull(channels, "channels must not be null");
      this.channels = List.copyOf(channels);
      return this;
    }

    public Builder user(@Nullable String user) {
      this.user = user;
      return this;
    }

    public Builder elements(List<String> elements) {
      Objects.requireNonNull(elements, "elements must not be null");
      this.elements = List.copyOf(elements);
      return this;
    }

    public Builder status(ActionStatus status) {
      this.status = Objects.requireNonNull(status, "status must not be null");
      return this;
    }

    public Builder executedAt(@Nullable Instant executedAt) {
      this.executedAt = executedAt;
      return this;
    }

    public Builder error(@Nullable String error) {
      this.error = error;
      return this;
    }

    public Builder legacySource(@Nullable LegacySource legacySource) {
      this.legacySource = legacySource;
      return this;
    }

    public ScheduledAction build() {
      return new ScheduledAction(this);
    }
  }
}
