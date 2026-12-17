package com.sitepark.ies.scheduling.core.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * The result of checking parameter values against the parameters of a task type.
 *
 * <p>A task type, an importer or a form checks values with {@link #validate} before it uses them.
 * The check never throws: {@link #errors()} names every value that does not fit, and {@link
 * #values()} holds the values that fit, with the defaults of the parameters that are not set.
 */
public final class TaskParameterValidation {

  private static final Pattern DIGITS = Pattern.compile("\\d+");

  private final Map<String, Object> fittingValues;

  private final List<ParameterError> foundErrors;

  private TaskParameterValidation(Map<String, Object> values, List<ParameterError> errors) {
    this.fittingValues = Collections.unmodifiableMap(values);
    this.foundErrors = List.copyOf(errors);
  }

  /**
   * Checks the values against the parameters.
   *
   * <p>A value is wrong if its parameter is unknown, if it has the wrong kind or if a required
   * parameter has neither a value nor a default.
   *
   * @param schema the parameters of the task type
   * @param values the values by parameter name
   */
  public static TaskParameterValidation validate(
      List<TaskParameter> schema, Map<String, Object> values) {
    Objects.requireNonNull(schema, "schema is null");
    Objects.requireNonNull(values, "values is null");
    List<ParameterError> errors = new ArrayList<>();
    @SuppressWarnings("PMD.UseConcurrentHashMap") // local, keeps the order of the schema
    Map<String, Object> checked = new LinkedHashMap<>();
    Set<String> known = schema.stream().map(TaskParameter::name).collect(Collectors.toSet());
    values.keySet().stream()
        .filter(name -> !known.contains(name))
        .sorted()
        .forEach(name -> errors.add(new ParameterError(name, "unknown")));
    for (TaskParameter parameter : schema) {
      Object value = values.get(parameter.name());
      if (value == null) {
        value = parameter.defaultValue();
      }
      if (value == null) {
        if (parameter.required()) {
          errors.add(new ParameterError(parameter.name(), "required"));
        }
        continue;
      }
      String reason = invalidReason(parameter, value);
      if (reason == null) {
        checked.put(parameter.name(), value);
      } else {
        errors.add(new ParameterError(parameter.name(), reason));
      }
    }
    return new TaskParameterValidation(checked, errors);
  }

  /**
   * The values that fit their parameter, in the order of the parameters, with the default of each
   * parameter that has no value. Values that do not fit are left out.
   */
  public Map<String, Object> values() {
    return this.fittingValues;
  }

  /** The values that do not fit, unknown parameters first; empty if all fit. */
  public List<ParameterError> errors() {
    return this.foundErrors;
  }

  /** Whether all values fit. */
  public boolean isValid() {
    return this.foundErrors.isEmpty();
  }

  /** Why the value does not fit the parameter, {@code null} if it does. */
  private static @Nullable String invalidReason(TaskParameter parameter, Object value) {
    return fits(parameter, value) ? null : reason(parameter.type());
  }

  private static boolean fits(TaskParameter parameter, Object value) {
    return switch (parameter.type()) {
      case STRING -> value instanceof String;
      case SECRET_REF -> value instanceof String name && !name.isBlank();
      case INT -> isWholeNumber(value);
      case BOOL -> value instanceof Boolean;
      case ENUM -> parameter.options().contains(value);
      case ENTRY -> value instanceof String id && DIGITS.matcher(id).matches();
    };
  }

  private static String reason(TaskParameterType type) {
    return switch (type) {
      case STRING -> "not a text";
      case SECRET_REF -> "not the name of a secret";
      case INT -> "not a whole number";
      case BOOL -> "not true or false";
      case ENUM -> "not one of the options";
      case ENTRY -> "not an entry id";
    };
  }

  private static boolean isWholeNumber(Object value) {
    return value instanceof Integer
        || value instanceof Long
        || value instanceof Short
        || value instanceof Byte;
  }

  @Override
  public String toString() {
    return "TaskParameterValidation[values="
        + this.fittingValues
        + ", errors="
        + this.foundErrors
        + "]";
  }

  /**
   * A value that does not fit its parameter.
   *
   * @param name the name of the parameter
   * @param reason why the value does not fit, e.g. {@code required}, {@code unknown} or {@code not
   *     a whole number}
   */
  public record ParameterError(String name, String reason) {

    public ParameterError {
      Objects.requireNonNull(name, "name is null");
      Objects.requireNonNull(reason, "reason is null");
    }
  }
}
