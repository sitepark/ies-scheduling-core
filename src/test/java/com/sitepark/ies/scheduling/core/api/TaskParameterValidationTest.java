package com.sitepark.ies.scheduling.core.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.sitepark.ies.scheduling.core.api.TaskParameterValidation.ParameterError;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class TaskParameterValidationTest {

  private static final List<TaskParameter> SCHEMA =
      List.of(
          TaskParameter.required("source", TaskParameterType.STRING, "Source"),
          TaskParameter.withDefault("count", TaskParameterType.INT, 10, "Count"),
          TaskParameter.optional("flag", TaskParameterType.BOOL, "Flag"));

  @Test
  void validValuesGetTheDefaults() {
    TaskParameterValidation validation =
        TaskParameterValidation.validate(SCHEMA, Map.of("source", "a"));

    assertThat(validation.isValid()).isTrue();
    assertThat(validation.errors()).isEmpty();
    assertThat(validation.values())
        .containsExactly(Map.entry("source", "a"), Map.entry("count", 10));
  }

  @Test
  void everyWrongValueIsNamedWithoutAnException() {
    TaskParameterValidation validation =
        TaskParameterValidation.validate(
            SCHEMA, Map.of("count", "3", "flag", true, "other", 1, "another", 2));

    assertThat(validation.isValid()).isFalse();
    assertThat(validation.errors())
        .containsExactly(
            new ParameterError("another", "unknown"),
            new ParameterError("other", "unknown"),
            new ParameterError("source", "required"),
            new ParameterError("count", "not a whole number"));
    assertThat(validation.values()).containsExactly(Map.entry("flag", true));
  }

  @Test
  void theValuesCannotBeChanged() {
    TaskParameterValidation validation =
        TaskParameterValidation.validate(SCHEMA, Map.of("source", "a"));

    assertThat(validation.values()).isUnmodifiable();
  }
}
