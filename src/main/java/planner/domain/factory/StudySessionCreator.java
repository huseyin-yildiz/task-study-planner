package planner.domain.factory;

import java.time.LocalDateTime;
import java.util.Set;
import planner.domain.Task;
import planner.domain.TaskType;
import planner.domain.strategy.Weekly;

/** A study session at the given date and time, repeating every week on the same day. */
public final class StudySessionCreator extends PlanItemCreator {

    static final int SESSION_MINUTES = 90;

    @Override
    protected Task newTask(String title, LocalDateTime start, LocalDateTime now) {
        if (start == null) {
            throw new IllegalArgumentException("A study session needs a date and time.");
        }
        return Task.builder(title)
                .type(TaskType.STUDY_SESSION)
                .deadline(start)
                .estimatedMinutes(SESSION_MINUTES)
                .recurrence(new Weekly(Set.of(start.getDayOfWeek())))
                .tags("study")
                .createdAt(now)
                .build();
    }
}
