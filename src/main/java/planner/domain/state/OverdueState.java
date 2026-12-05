package planner.domain.state;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import planner.domain.Task;

/**
 * The deadline has passed: the task can only be completed or edited (rescheduled). Once the
 * deadline is in the future again it goes back to In Progress if it had been started.
 */
public final class OverdueState implements TaskState {

    public static final OverdueState INSTANCE = new OverdueState();

    private static final Set<TaskAction> ACTIONS =
            Collections.unmodifiableSet(EnumSet.of(TaskAction.COMPLETE, TaskAction.EDIT));

    private OverdueState() {
    }

    @Override
    public TaskStatus status() {
        return TaskStatus.OVERDUE;
    }

    @Override
    public Set<TaskAction> allowedActions() {
        return ACTIONS;
    }

    @Override
    public TaskState complete(Task task) {
        return CompletedState.INSTANCE;
    }

    @Override
    public TaskState onTimeChanged(Task task, LocalDateTime now) {
        if (task.isPastDeadline(now)) {
            return this;
        }
        return task.startedAt().isPresent() ? InProgressState.INSTANCE : ToDoState.INSTANCE;
    }
}
