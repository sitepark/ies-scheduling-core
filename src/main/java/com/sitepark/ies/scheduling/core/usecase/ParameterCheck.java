package com.sitepark.ies.scheduling.core.usecase;

import com.sitepark.ies.scheduling.core.api.TaskParameter;
import com.sitepark.ies.scheduling.core.api.TaskParameterValidation;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException.ParameterError;
import java.util.List;
import java.util.Map;

/** Checks the parameters of a task against the parameters of its type. */
final class ParameterCheck {

  private ParameterCheck() {}

  /**
   * The parameters of a task, with the defaults of the parameters it does not set.
   *
   * @throws InvalidTaskParametersException if a required parameter is missing, a value has the
   *     wrong kind or a parameter is unknown
   */
  static Map<String, Object> check(List<TaskParameter> schema, Map<String, Object> values) {
    TaskParameterValidation validation = TaskParameterValidation.validate(schema, values);
    if (!validation.isValid()) {
      throw new InvalidTaskParametersException(
          validation.errors().stream()
              .map(error -> new ParameterError(error.name(), error.reason()))
              .toList());
    }
    return validation.values();
  }
}
