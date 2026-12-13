package planner.domain.factory;

import java.time.LocalDateTime;
import java.util.List;
import planner.domain.Priority;
import planner.domain.Task;
import planner.domain.TaskType;

public final class AssignmentCreator extends PlanItemCreator {

    @Override
    protected Task newTask(String title, LocalDateTime deadline, LocalDateTime now) {
        return Task.builder(title)
                .type(TaskType.ASSIGNMENT)
                .priority(Priority.HIGH)
                .deadline(deadline)
                .tags("assignment")
                .createdAt(now)
                .build();
    }

    @Override
    protected List<Step> steps() {
        return List.of(
                new Step("Read the assignment", 30, 5),
                new Step("Work on the solution", 240, 2),
                new Step("Review and submit", 60, 0));
    }
}
