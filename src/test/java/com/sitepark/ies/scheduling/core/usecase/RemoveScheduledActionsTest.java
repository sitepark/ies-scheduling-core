package com.sitepark.ies.scheduling.core.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.sitepark.ies.scheduling.core.port.ScheduledActionRepository;
import org.junit.jupiter.api.Test;

class RemoveScheduledActionsTest {

  @Test
  void removesTheActionsOfTheEntry() {
    ScheduledActionRepository repository = mock();

    new RemoveScheduledActions(repository).execute("42");

    verify(repository).removeByEntry("42");
  }

  @Test
  void rejectsMissingEntryId() {
    ScheduledActionRepository repository = mock();
    RemoveScheduledActions useCase = new RemoveScheduledActions(repository);

    assertThatThrownBy(() -> useCase.execute(null)).isInstanceOf(NullPointerException.class);
  }
}
