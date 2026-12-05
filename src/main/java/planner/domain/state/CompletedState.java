package planner.domain.state;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import planner.domain.Task;

/** Only reopening is allowed; a completed task never becomes overdue. */
public final class CompletedState implements TaskState {

    public static final CompletedState INSTANCE = new CompletedState();

    private static final Set<TaskAction> ACTIONS = Collections.unmodifiableSet(EnumSet.of(TaskAction.REOPEN));

    private CompletedState() {
    }

    @Override
    public TaskStatus status() {
        return TaskStatus.COMPLETED;
    }

    @Override
    public Set<TaskAction> allowedActions() {
        return ACTIONS;
    }

    @Override
    public TaskState reopen(Task task) {
        return ToDoState.INSTANCE;
    }
}
