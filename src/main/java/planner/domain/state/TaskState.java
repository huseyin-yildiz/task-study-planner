package planner.domain.state;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import planner.domain.Task;

/**
 * State: each lifecycle state decides which actions a task allows and which state comes next.
 * Task only delegates. The states keep no data of their own, so one shared instance of each
 * serves every task.
 */
public interface TaskState {

    TaskStatus status();

    Set<TaskAction> allowedActions();

    default boolean allows(TaskAction action) {
        return allowedActions().contains(action);
    }

    default void require(Task task, TaskAction action) {
        if (!allows(action)) {
            throw refused(task, action);
        }
    }

    default TaskState start(Task task) {
        throw refused(task, TaskAction.START);
    }

    default TaskState pause(Task task) {
        throw refused(task, TaskAction.PAUSE);
    }

    default TaskState complete(Task task) {
        throw refused(task, TaskAction.COMPLETE);
    }

    default TaskState reopen(Task task) {
        throw refused(task, TaskAction.REOPEN);
    }

    /** Called when time passes or the deadline changes; this is where Overdue is detected. */
    default TaskState onTimeChanged(Task task, LocalDateTime now) {
        return this;
    }

    private IllegalStateException refused(Task task, TaskAction action) {
        return new IllegalStateException("Cannot " + action.verb() + " '" + task.title() + "': it is "
                + status().label().toLowerCase(Locale.ROOT) + ".");
    }

    static TaskState of(TaskStatus status) {
        switch (status) {
            case TODO:
                return ToDoState.INSTANCE;
            case IN_PROGRESS:
                return InProgressState.INSTANCE;
            case OVERDUE:
                return OverdueState.INSTANCE;
            case COMPLETED:
                return CompletedState.INSTANCE;
            default:
                throw new IllegalArgumentException("Unknown status " + status);
        }
    }
}
