package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.entity.ScheduledAction;

/**
 * The handover from the scheduler of the former world while both exist: it tells whether the old
 * scheduler still waits to run an action, and learns which ones the new scheduler executed, so
 * that no action runs twice when switching over or back.
 */
public interface ExecutionHandover {

  /** No scheduler of the former world: every action is still to be run. */
  ExecutionHandover NONE =
      new ExecutionHandover() {
        @Override
        public boolean stillQueued(ScheduledAction action) {
          return true;
        }

        @Override
        public void executed(ScheduledAction action) {}
      };

  /** Whether the action has not been run by the former world yet. */
  boolean stillQueued(ScheduledAction action);

  /** Tells the former world that the action was executed. */
  void executed(ScheduledAction action);
}
