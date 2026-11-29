package planner.domain.strategy;

import java.time.LocalDateTime;
import java.util.Optional;
import planner.domain.Priority;

/** What the sorting policies need to know about a task. {@code Task} implements this. */
public interface Sortable {

    Optional<LocalDateTime> deadline();

    Priority priority();

    /** The name of the course or project the task belongs to, if any. */
    Optional<String> groupName();

    boolean isCompleted();
}
