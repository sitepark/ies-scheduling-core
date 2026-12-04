package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.TaskParameter;
import com.sitepark.ies.scheduling.core.api.TaskParameterType;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException.ParameterError;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** Checks the parameters of a task against the parameters of its type. */
final class ParameterCheck {

  private static final Pattern DIGITS = Pattern.compile("\\d+");

  private ParameterCheck() {}

  /**
   * The parameters of a task, with the defaults of the parameters it does not set.
   *
   * @throws InvalidTaskParametersException if a required parameter is missing, a value has the
   *     wrong kind or a parameter is unknown
   */
  static Map<String, Object> check(List<TaskParameter> schema, Map<String, Object> values) {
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
    if (!errors.isEmpty()) {
      throw new InvalidTaskParametersException(errors);
    }
    return checked;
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
}
