package com.sitepark.ies.scheduling.core.api;

import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * A parameter of a task type, as a form shows it and as the parameters of a task are checked
 * against it.
 *
 * @param name the key of the parameter in the parameters of a task
 * @param type the kind of value
 * @param required whether a task must set it; a missing parameter with a default is set to it
 * @param defaultValue the value a task gets when it does not set the parameter
 * @param label the label of the parameter in a form
 * @param options the values an {@link TaskParameterType#ENUM} parameter takes, empty otherwise
 */
public record TaskParameter(
    String name,
    TaskParameterType type,
    boolean required,
    @Nullable Object defaultValue,
    String label,
    List<String> options) {

  public TaskParameter {
    Objects.requireNonNull(name, "name is null");
    Objects.requireNonNull(type, "type is null");
    Objects.requireNonNull(label, "label is null");
    options = List.copyOf(options);
    if (type == TaskParameterType.ENUM && options.isEmpty()) {
      throw new IllegalArgumentException("the enum parameter " + name + " has no options");
    }
    if (type != TaskParameterType.ENUM && !options.isEmpty()) {
      throw new IllegalArgumentException("only an enum parameter has options: " + name);
    }
  }

  /** An optional parameter without a default. */
  public static TaskParameter optional(String name, TaskParameterType type, String label) {
    return new TaskParameter(name, type, false, null, label, List.of());
  }

  /** A parameter that a task must set. */
  public static TaskParameter required(String name, TaskParameterType type, String label) {
    return new TaskParameter(name, type, true, null, label, List.of());
  }

  /** A parameter with a default, which a task gets when it does not set it. */
  public static TaskParameter withDefault(
      String name, TaskParameterType type, Object defaultValue, String label) {
    return new TaskParameter(name, type, false, defaultValue, label, List.of());
  }

  /** A parameter that takes one of the given values. */
  public static TaskParameter oneOf(
      String name,
      boolean required,
      @Nullable String defaultValue,
      String label,
      String... options) {
    return new TaskParameter(
        name, TaskParameterType.ENUM, required, defaultValue, label, List.of(options));
  }
}
