package planner.domain.factory;

import java.time.LocalDateTime;
import java.util.List;
import planner.domain.Task;
import planner.domain.TaskType;

/**
 * Factory Method: {@link #create} is the same for every kind of plan item, while each subclass
 * decides in {@link #newTask} what kind of task is made and lists the subtasks it starts with.
 */
public abstract class PlanItemCreator {

    /** A default subtask, due the given number of days before the main deadline. */
    protected record Step(String title, int estimatedMinutes, int daysBeforeDeadline) {
    }

    public static PlanItemCreator forType(TaskType type) {
        switch (type) {
            case ASSIGNMENT:
                return new AssignmentCreator();
            case EXAM_PREPARATION:
                return new ExamPreparationCreator();
            case READING:
                return new ReadingCreator();
            case STUDY_SESSION:
                return new StudySessionCreator();
            default:
                return new TaskCreator();
        }
    }

    /** Creates the task with its default subtasks. The deadline may be null unless the kind needs one. */
    public final Task create(String title, LocalDateTime deadline, LocalDateTime now) {
        Task task = newTask(title, deadline, now);
        for (Step step : steps()) {
            task.add(Task.builder(step.title())
                    .estimatedMinutes(step.estimatedMinutes())
                    .deadline(stepDeadline(step, deadline, now))
                    .createdAt(now)
                    .build());
        }
        return task;
    }

    /** The factory method. */
    protected abstract Task newTask(String title, LocalDateTime deadline, LocalDateTime now);

    protected List<Step> steps() {
        return List.of();
    }

    // A step that would already be late when the task is created shares the main deadline instead.
    private static LocalDateTime stepDeadline(Step step, LocalDateTime deadline, LocalDateTime now) {
        if (deadline == null) {
            return null;
        }
        LocalDateTime due = deadline.minusDays(step.daysBeforeDeadline());
        return due.isBefore(now) ? deadline : due;
    }
}
