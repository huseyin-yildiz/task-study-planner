package planner.domain.factory;

import java.time.LocalDateTime;
import java.util.List;
import planner.domain.Priority;
import planner.domain.Task;
import planner.domain.TaskType;

public final class ExamPreparationCreator extends PlanItemCreator {

    @Override
    protected Task newTask(String title, LocalDateTime deadline, LocalDateTime now) {
        return Task.builder(title)
                .type(TaskType.EXAM_PREPARATION)
                .priority(Priority.HIGH)
                .deadline(deadline)
                .reminderAt(deadline == null ? null : deadline.minusDays(1))
                .tags("exam")
                .createdAt(now)
                .build();
    }

    @Override
    protected List<Step> steps() {
        return List.of(
                new Step("Summarize the lecture notes", 120, 7),
                new Step("Solve past exams", 240, 3),
                new Step("Review mistakes", 90, 1));
    }
}
