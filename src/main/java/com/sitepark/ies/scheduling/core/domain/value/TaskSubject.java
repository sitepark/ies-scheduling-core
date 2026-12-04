package com.sitepark.ies.scheduling.core.domain.value;

import java.util.Objects;

/**
 * The thing a task refers to, e.g. an entry. It is used to filter tasks and to remove them with
 * their subject.
 *
 * @param type the kind of the subject, e.g. {@code entry}
 * @param id the id of the subject
 */
public record TaskSubject(String type, long id) {

  public TaskSubject {
    Objects.requireNonNull(type, "type is null");
  }
}
