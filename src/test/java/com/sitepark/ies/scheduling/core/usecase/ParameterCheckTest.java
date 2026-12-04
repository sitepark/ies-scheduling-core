package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sitepark.ies.scheduling.core.api.TaskParameter;
import com.sitepark.ies.scheduling.core.api.TaskParameterType;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException;
import com.sitepark.ies.scheduling.core.domain.exception.InvalidTaskParametersException.ParameterError;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

@SuppressWarnings({"PMD.UnitTestContainsTooManyAsserts", "PMD.AvoidInstantiatingObjectsInLoops"})
class ParameterCheckTest {

  private static final List<TaskParameter> SCHEMA =
      List.of(
          TaskParameter.optional("text", TaskParameterType.STRING, "Text"),
          TaskParameter.optional("count", TaskParameterType.INT, "Count"),
          TaskParameter.optional("flag", TaskParameterType.BOOL, "Flag"),
          TaskParameter.oneOf("mode", false, null, "Mode", "full", "delta"),
          TaskParameter.optional("secret", TaskParameterType.SECRET_REF, "Secret"),
          TaskParameter.optional("entry", TaskParameterType.ENTRY, "Entry"));

  @Test
  void aValueOfTheRightKindIsKept() {
    List<Map.Entry<String, Object>> valid =
        List.of(
            Map.entry("text", "a"),
            Map.entry("count", 3),
            Map.entry("count", 3L),
            Map.entry("flag", true),
            Map.entry("mode", "delta"),
            Map.entry("secret", "import.password"),
            Map.entry("entry", "4711"));
    for (Map.Entry<String, Object> value : valid) {
      assertThat(ParameterCheck.check(SCHEMA, Map.ofEntries(value)))
          .as(value.toString())
          .isEqualTo(Map.ofEntries(value));
    }
  }

  @Test
  void aValueOfTheWrongKindIsRefused() {
    List<List<Object>> invalid =
        List.of(
            List.of("text", 1, "not a text"),
            List.of("count", 1.5, "not a whole number"),
            List.of("count", "3", "not a whole number"),
            List.of("flag", "true", "not true or false"),
            List.of("mode", "other", "not one of the options"),
            List.of("secret", " ", "not the name of a secret"),
            List.of("entry", "a1", "not an entry id"));
    for (List<Object> value : invalid) {
      String name = (String) value.get(0);
      Map<String, Object> values = Map.of(name, value.get(1));
      assertThatThrownBy(() -> ParameterCheck.check(SCHEMA, values))
          .as(value.toString())
          .isInstanceOfSatisfying(
              InvalidTaskParametersException.class,
              e ->
                  assertThat(e.getErrors())
                      .containsExactly(new ParameterError(name, (String) value.get(2))));
    }
  }
}
