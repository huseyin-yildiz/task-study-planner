package planner.domain.state;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import planner.domain.Task;

public final class InProgressState implements TaskState {

    public static final InProgressState INSTANCE = new InProgressState();

    private static final Set<TaskAction> ACTIONS =
            Collections.unmodifiableSet(EnumSet.of(TaskAction.PAUSE, TaskAction.COMPLETE, TaskAction.EDIT));

    private InProgressState() {
    }

    @Override
    public TaskStatus status() {
        return TaskStatus.IN_PROGRESS;
    }

    @Override
    public Set<TaskAction> allowedActions() {
        return ACTIONS;
    }

    @Override
    public TaskState pause(Task task) {
        return ToDoState.INSTANCE;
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
