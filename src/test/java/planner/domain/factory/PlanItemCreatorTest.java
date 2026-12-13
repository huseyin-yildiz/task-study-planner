package planner.domain.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import planner.domain.PlanItem;
import planner.domain.Priority;
import planner.domain.Task;
import planner.domain.TaskType;
import planner.domain.state.TaskStatus;
import planner.domain.strategy.Weekly;

class PlanItemCreatorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final LocalDateTime EXAM = LocalDateTime.of(2026, 12, 20, 10, 0);

    private static List<Task> subtasks(Task task) {
        return task.children().stream().map(Task.class::cast).toList();
    }

    @Test
    void examPreparationComesWithStepsSpreadBeforeTheExam() {
        Task task = new ExamPreparationCreator().create("CS542 final", EXAM, NOW);

        assertEquals(TaskType.EXAM_PREPARATION, task.type());
        assertEquals(Priority.HIGH, task.priority());
        assertEquals(Optional.of(EXAM.minusDays(1)), task.reminderAt());
        assertEquals(
                List.of("Summarize the lecture notes", "Solve past exams", "Review mistakes"),
                subtasks(task).stream().map(Task::title).toList());
        assertEquals(
                List.of(EXAM.minusDays(7), EXAM.minusDays(3), EXAM.minusDays(1)),
                subtasks(task).stream().map(t -> t.deadline().orElseThrow()).toList());
        assertEquals(450, task.estimatedMinutes());
        for (Task subtask : subtasks(task)) {
            assertEquals(TaskStatus.TODO, subtask.status());
            assertEquals(NOW, subtask.createdAt());
        }
    }

    @Test
    void stepsThatWouldAlreadyBeLateShareTheMainDeadline() {
        LocalDateTime soon = NOW.plusDays(2);
        Task task = new ExamPreparationCreator().create("Quiz", soon, NOW);

        assertEquals(
                List.of(soon, soon, soon.minusDays(1)),
                subtasks(task).stream().map(t -> t.deadline().orElseThrow()).toList());
    }

    @Test
    void withoutDeadlineNoStepHasOne() {
        Task task = new ReadingCreator().create("Chapter 3", null, NOW);

        assertEquals(TaskType.READING, task.type());
        assertEquals(3, task.children().size());
        for (Task subtask : subtasks(task)) {
            assertTrue(subtask.deadline().isEmpty());
        }
    }

    @Test
    void assignmentIsHighPriorityAndEndsWithSubmission() {
        LocalDateTime due = LocalDateTime.of(2026, 12, 16, 23, 55);
        Task task = new AssignmentCreator().create("Progress report", due, NOW);

        assertEquals(Priority.HIGH, task.priority());
        assertEquals(Set.of("assignment"), task.tags());
        Task last = subtasks(task).get(2);
        assertEquals("Review and submit", last.title());
        assertEquals(Optional.of(due), last.deadline());
    }

    @Test
    void studySessionRepeatsEveryWeekOnItsDay() {
        LocalDateTime thursday = LocalDateTime.of(2026, 12, 3, 14, 0);
        Task session = new StudySessionCreator().create("Library session", thursday, NOW);

        assertEquals(TaskType.STUDY_SESSION, session.type());
        assertEquals(Optional.of(new Weekly(Set.of(DayOfWeek.THURSDAY))), session.recurrence());
        assertEquals(StudySessionCreator.SESSION_MINUTES, session.estimatedMinutes());
        assertTrue(session.isLeaf());
        assertEquals(
                Optional.of(thursday.plusWeeks(1)),
                session.nextOccurrence(thursday.plusHours(2)).orElseThrow().deadline());
        assertThrows(IllegalArgumentException.class, () -> new StudySessionCreator().create("No time", null, NOW));
    }

    @Test
    void eachTypeHasACreatorThatMakesThatType() {
        for (TaskType type : TaskType.values()) {
            Task task = PlanItemCreator.forType(type).create("Item", EXAM, NOW);
            assertEquals(type, task.type());
        }
        PlanItem plain = new TaskCreator().create("Buy notebook", null, NOW);
        assertTrue(plain.isLeaf());
    }
}
