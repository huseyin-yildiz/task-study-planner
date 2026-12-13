package planner.domain.factory;

import java.time.LocalDateTime;
import planner.domain.Task;
import planner.domain.TaskType;

/** A plain task without default subtasks. */
public final class TaskCreator extends PlanItemCreator {

    @Override
    protected Task newTask(String title, LocalDateTime deadline, LocalDateTime now) {
        return Task.builder(title).type(TaskType.TASK).deadline(deadline).createdAt(now).build();
    }
}
