package com.sitepark.ies.scheduling.core.domain.value;

/**
 * The raw values of a calendar entry of the former world ({@code CalendarEntry}), kept to build
 * the calendar of an article back exactly, without time zone or rounding differences.
 *
 * @param startDay the day the entry starts, in milliseconds
 * @param from the start time within the day, in milliseconds
 * @param to the end time within the day, in milliseconds
 * @param allDay whether the entry lasts the whole day
 */
public record LegacyCalendarEntry(long startDay, long from, long to, boolean allDay) {}
