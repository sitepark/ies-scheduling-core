package com.sitepark.ies.scheduling.core.domain.value;

import java.util.Objects;
import java.util.Optional;

/**
 * Where a scheduled action came from in the content of an article of the former world: the
 * calendar field, the calendar entry and the task. It lets the calendar of the article be built
 * back without loss while the old API and the forms still edit calendars.
 *
 * @param field the calendar field, e.g. {@code publicationTo} or {@code scheduledJobs[0].scheduledJob}
 * @param locale the locale of the field, {@code null} for the default
 * @param calendarIndex the index of the calendar entry within the field
 * @param taskIndex the index of the task within the field
 * @param taskTag the kind of the task, e.g. {@code depublishTask}
 * @param taskOffset the offset of the task from the date of the calendar entry, in milliseconds
 * @param taskDateType the date type of the task as the form stores it
 * @param uid the uid text of a scheduled job, {@code null} for the fixed fields
 * @param calendar the raw values of the calendar entry
 */
public record LegacySource(
    String field,
    String locale,
    int calendarIndex,
    int taskIndex,
    String taskTag,
    long taskOffset,
    int taskDateType,
    String uid,
    LegacyCalendarEntry calendar) {

  public LegacySource {
    Objects.requireNonNull(field, "field is null");
    Objects.requireNonNull(taskTag, "taskTag is null");
    Objects.requireNonNull(calendar, "calendar is null");
  }

  /** The locale of the field, if it is not the default. */
  public Optional<String> localeIfAny() {
    return Optional.ofNullable(this.locale);
  }

  /** The uid text of a scheduled job, if the action belongs to one. */
  public Optional<String> uidIfAny() {
    return Optional.ofNullable(this.uid);
  }
}
