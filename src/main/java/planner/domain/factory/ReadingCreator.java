package planner.domain.factory;

import java.time.LocalDateTime;
import java.util.List;
import planner.domain.Task;
import planner.domain.TaskType;

public final class ReadingCreator extends PlanItemCreator {

    @Override
    protected Task newTask(String title, LocalDateTime deadline, LocalDateTime now) {
        return Task.builder(title)
                .type(TaskType.READING)
                .deadline(deadline)
                .tags("reading")
                .createdAt(now)
                .build();
    }

    @Override
    protected List<Step> steps() {
        return List.of(
                new Step("Skim the text", 20, 2),
                new Step("Read closely", 60, 1),
                new Step("Write a short summary", 30, 0));
    }
}
