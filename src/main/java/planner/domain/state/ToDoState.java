package planner.domain.state;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import planner.domain.Task;

public final class ToDoState implements TaskState {

    public static final ToDoState INSTANCE = new ToDoState();

    private static final Set<TaskAction> ACTIONS =
            Collections.unmodifiableSet(EnumSet.of(TaskAction.START, TaskAction.COMPLETE, TaskAction.EDIT));

    private ToDoState() {
    }

    @Override
    public TaskStatus status() {
        return TaskStatus.TODO;
    }

    @Override
    public Set<TaskAction> allowedActions() {
        return ACTIONS;
    }

    @Override
    public TaskState start(Task task) {
        return InProgressState.INSTANCE;
    }

    @Override
    public TaskState complete(Task task) {
        return CompletedState.INSTANCE;
    }

    @Override
    public TaskState onTimeChanged(Task task, LocalDateTime now) {
        return task.isPastDeadline(now) ? OverdueState.INSTANCE : this;
    }
}
