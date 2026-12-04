package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;
import com.sitepark.ies.scheduling.core.domain.value.ActionKind;
import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import java.time.Instant;
import java.util.List;
import java.util.OptionalLong;
import org.junit.jupiter.api.Test;

@SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
class GetScheduledActionsTest {

  @Test
  void returnsTheActionsAndTheLegacyVersion() {
    ScheduledActionRepository repository = mock();
    ScheduledAction action =
        ScheduledAction.builder()
            .entryId("42")
            .kind(ActionKind.PUBLISH)
            .dueAt(Instant.parse("2027-01-01T00:00:00Z"))
            .build();
    when(repository.getByEntry("42")).thenReturn(List.of(action));
    when(repository.getSourceVersion("42")).thenReturn(OptionalLong.of(7));

    GetScheduledActions.Result result = new GetScheduledActions(repository).execute("42");

    assertThat(result.actions()).as("the actions of the entry").containsExactly(action);
    assertThat(result.legacyVersion()).as("the legacy version").hasValue(7);
  }

  @Test
  void rejectsMissingEntryId() {
    GetScheduledActions useCase = new GetScheduledActions(mock());

    assertThatThrownBy(() -> useCase.execute(null)).isInstanceOf(NullPointerException.class);
  }
}
