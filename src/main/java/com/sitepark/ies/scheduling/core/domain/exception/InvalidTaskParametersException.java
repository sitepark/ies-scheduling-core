package com.sitepark.ies.scheduling.core.domain.exception;

import java.io.Serial;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** The parameters of a task do not match the schema of its type. */
public class InvalidTaskParametersException extends InvalidTaskException {

  @Serial private static final long serialVersionUID = 1L;

  /**
   * What is wrong with a parameter.
   *
   * @param name the name of the parameter
   * @param reason what is wrong, e.g. {@code required}
   */
  public record ParameterError(String name, String reason) {
    public ParameterError {
      Objects.requireNonNull(name, "name is null");
      Objects.requireNonNull(reason, "reason is null");
    }
  }

  @SuppressWarnings("serial")
  private final List<ParameterError> errors;

  public InvalidTaskParametersException(List<ParameterError> errors) {
    super(
        "invalid parameters: "
            + errors.stream()
                .map(error -> error.name() + " " + error.reason())
                .collect(Collectors.joining(", ")));
    this.errors = List.copyOf(errors);
  }

  /** What is wrong, per parameter. */
  public List<ParameterError> getErrors() {
    return this.errors;
  }
}
