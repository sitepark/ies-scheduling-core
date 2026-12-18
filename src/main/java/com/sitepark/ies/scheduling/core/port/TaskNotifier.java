package com.sitepark.ies.scheduling.core.port;

import com.sitepark.ies.scheduling.core.domain.value.TaskNotice;

/**
 * Tells the recipients of a task about one of its runs, in each channel of its notification. A
 * notification that cannot be sent is logged; it never changes the result of the run.
 */
@FunctionalInterface
public interface TaskNotifier {

  void notify(TaskNotice notice);
}
