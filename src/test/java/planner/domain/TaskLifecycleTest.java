package planner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import planner.domain.state.CompletedState;
import planner.domain.state.TaskAction;
import planner.domain.state.TaskStatus;

class TaskLifecycleTest {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final LocalDateTime DEADLINE = LocalDateTime.of(2026, 12, 10, 23, 59);
    private static final LocalDateTime BEFORE = DEADLINE.minusDays(2);
    private static final LocalDateTime AFTER = DEADLINE.plusMinutes(1);

    private static Task task(String title) {
        return Task.builder(title).deadline(DEADLINE).createdAt(CREATED).build();
    }

    @Test
    void startPauseCompleteAndReopen() {
        Task task = task("Essay");
        assertEquals(TaskStatus.TODO, task.status());

        task.start(BEFORE);
        assertEquals(TaskStatus.IN_PROGRESS, task.status());
        assertEquals(Optional.of(BEFORE), task.startedAt());

        task.pause();
        assertEquals(TaskStatus.TODO, task.status());
        assertTrue(task.startedAt().isEmpty());

        task.complete(BEFORE);
        assertEquals(TaskStatus.COMPLETED, task.status());
        assertEquals(Optional.of(BEFORE), task.completedAt());

        task.reopen(BEFORE);
        assertEquals(TaskStatus.TODO, task.status());
        assertTrue(task.completedAt().isEmpty());
    }

    @Test
    void eachStateRefusesWhatItDoesNotAllow() {
        Task task = task("Essay");
        assertThrows(IllegalStateException.class, task::pause);
        assertThrows(IllegalStateException.class, () -> task.reopen(BEFORE));

        task.start(BEFORE);
        assertThrows(IllegalStateException.class, () -> task.start(BEFORE));

        task.complete(BEFORE);
        assertEquals(EnumSet.of(TaskAction.REOPEN), task.state().allowedActions());
        assertThrows(IllegalStateException.class, () -> task.complete(BEFORE));
        assertThrows(IllegalStateException.class, () -> task.edit(task.toBuilder().title("New"), BEFORE));
        assertEquals("Essay", task.title());
        assertSame(CompletedState.INSTANCE, task.state(), "a refused action leaves the state unchanged");
    }

    @Test
    void overdueIsDetectedFromTheDeadline() {
        Task task = task("Quiz");

        assertFalse(task.refresh(DEADLINE), "due exactly now is not late yet");
        assertTrue(task.refresh(AFTER));
        assertEquals(TaskStatus.OVERDUE, task.status());
        assertEquals(EnumSet.of(TaskAction.COMPLETE, TaskAction.EDIT), task.state().allowedActions());
        assertThrows(IllegalStateException.class, () -> task.start(AFTER));

        task.complete(AFTER);
        assertFalse(task.refresh(AFTER.plusDays(5)), "completed tasks never become overdue");
    }

    @Test
    void tasksWithoutDeadlineAreNeverOverdue() {
        Task task = Task.builder("Read").createdAt(CREATED).build();

        assertFalse(task.refresh(AFTER.plusYears(1)));
        assertEquals(TaskStatus.TODO, task.status());
    }

    @Test
    void reschedulingReturnsToThePreviousActiveState() {
        Task started = task("Report");
        Task notStarted = task("Slides");
        started.start(BEFORE);
        started.refresh(AFTER);
        notStarted.refresh(AFTER);

        started.edit(started.toBuilder().deadline(AFTER.plusDays(3)), AFTER);
        notStarted.edit(notStarted.toBuilder().deadline(AFTER.plusDays(3)), AFTER);

        assertEquals(TaskStatus.IN_PROGRESS, started.status());
        assertEquals(TaskStatus.TODO, notStarted.status());
    }

    @Test
    void reopeningAfterTheDeadlineGoesStraightToOverdue() {
        Task task = task("Quiz");
        task.complete(BEFORE);

        task.reopen(AFTER);

        assertEquals(TaskStatus.OVERDUE, task.status());
    }

    @Test
    void completingATaskCompletesItsSubtasks() {
        Task homework = task("Homework");
        Task first = task("Problem 1");
        Task second = task("Problem 2");
        homework.add(first);
        homework.add(second);
        first.start(BEFORE);
        second.refresh(AFTER);

        homework.complete(AFTER);

        assertTrue(first.isCompleted() && second.isCompleted());
        assertEquals(1.0, homework.progress());
        assertEquals(0, homework.remainingMinutes());
    }

    @Test
    void reopeningASubtaskReopensItsCompletedParents() {
        Task project = task("Project");
        Task report = task("Report");
        Task draft = task("Draft");
        project.add(report);
        report.add(draft);
        project.complete(BEFORE);

        draft.reopen(BEFORE);

        assertEquals(TaskStatus.TODO, draft.status());
        assertEquals(TaskStatus.TODO, report.status());
        assertEquals(TaskStatus.TODO, project.status());
    }

    @Test
    void aCompletedTaskAcceptsOnlyCompletedSubtasks() {
        Task task = task("Homework");
        task.complete(BEFORE);

        assertThrows(IllegalStateException.class, () -> task.add(task("Extra problem")));
        task.add(Task.builder("Done earlier").createdAt(CREATED)
                .status(TaskStatus.COMPLETED).completedAt(BEFORE).build());
        assertEquals(1, task.children().size());
    }

    @Test
    void overdueCheckWalksTheWholeTree() {
        Plan plan = new Plan();
        PlanGroup course = new PlanGroup(GroupKind.COURSE, "Design Patterns", "CS 542");
        plan.add(course);
        Task parent = task("Term project");
        course.add(parent);
        parent.add(task("Progress report"));
        course.add(Task.builder("Later").deadline(AFTER.plusDays(7)).createdAt(CREATED).build());

        assertEquals(2, plan.updateOverdue(AFTER));
        assertEquals(0, plan.updateOverdue(AFTER), "nothing changes on a second check");
    }

    @Test
    void builderRestoresAndChecksALifecycle() {
        Task restored = Task.builder("Saved").createdAt(CREATED)
                .status(TaskStatus.IN_PROGRESS).startedAt(BEFORE).build();
        assertEquals(TaskStatus.IN_PROGRESS, restored.status());
        assertEquals(Optional.of(BEFORE), restored.startedAt());

        assertThrows(IllegalArgumentException.class, () -> Task.builder("x").createdAt(CREATED)
                .completedAt(BEFORE).build(), "completion time on an unfinished task");
        assertThrows(IllegalArgumentException.class, () -> Task.builder("x").createdAt(CREATED)
                .status(TaskStatus.IN_PROGRESS).build(), "in progress without start time");
        assertThrows(IllegalArgumentException.class, () -> Task.builder("x").createdAt(CREATED)
                .status(TaskStatus.COMPLETED).completedAt(CREATED.minusDays(1)).build());
    }
}
