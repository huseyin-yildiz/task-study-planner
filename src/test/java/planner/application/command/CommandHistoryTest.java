package planner.application.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import planner.domain.GroupKind;
import planner.domain.Plan;
import planner.domain.PlanGroup;
import planner.domain.PlanItem;
import planner.domain.Task;
import planner.domain.event.PlanEvents;

class CommandHistoryTest {

    private final Plan plan = new Plan();
    private final PlanGroup course = new PlanGroup(GroupKind.COURSE, "Design Patterns", "CS 542");
    private final Task proposal = Task.builder("Proposal").build();
    private final Task report = Task.builder("Report").build();
    private final Task demo = Task.builder("Demo").build();

    private final List<PlanItem> notified = new ArrayList<>();
    private CommandHistory history;

    @BeforeEach
    void setUp() {
        plan.add(course);
        course.add(proposal);
        course.add(report);
        course.add(demo);
        PlanEvents events = new PlanEvents();
        events.subscribe(notified::add);
        history = new CommandHistory(events);
    }

    @Test
    void createCanBeUndoneAndRedone() {
        Task exam = Task.builder("Exam").build();

        history.execute(new CreateCommand(course, exam));
        assertEquals(List.of(proposal, report, demo, exam), course.children());

        history.undo();
        assertEquals(List.of(proposal, report, demo), course.children());

        history.redo();
        assertEquals(List.of(proposal, report, demo, exam), course.children());
    }

    @Test
    void undoingADeleteRestoresThePositionAndTheSubtasks() {
        Task outline = Task.builder("Outline").build();
        report.add(outline);

        history.execute(new DeleteCommand(report));
        assertEquals(List.of(proposal, demo), course.children());

        history.undo();
        assertEquals(List.of(proposal, report, demo), course.children());
        assertEquals(List.of(outline), report.children());
    }

    @Test
    void severalCommandsAreUndoneInReverseOrder() {
        history.execute(new DeleteCommand(proposal));
        history.execute(new DeleteCommand(demo));
        history.execute(new DeleteCommand(report));

        history.undo();
        assertEquals(List.of(report), course.children());
        history.undo();
        history.undo();
        assertEquals(List.of(proposal, report, demo), course.children());
        assertFalse(history.canUndo());
    }

    @Test
    void aNewCommandDiscardsWhatCouldBeRedone() {
        history.execute(new DeleteCommand(report));
        history.undo();
        assertTrue(history.canRedo());

        history.execute(new DeleteCommand(demo));

        assertFalse(history.canRedo());
    }

    @Test
    void listenersAreToldAboutExecuteUndoAndRedo() {
        history.execute(new DeleteCommand(report));
        history.undo();
        history.redo();

        assertEquals(List.of(report, report, report), notified);
    }

    @Test
    void aRefusedCommandIsNeitherRememberedNorAnnounced() {
        report.complete(LocalDateTime.of(2026, 12, 18, 12, 0));
        Command refused = new CreateCommand(report, Task.builder("Late addition").build());

        assertThrows(IllegalStateException.class, () -> history.execute(refused));

        assertFalse(history.canUndo());
        assertTrue(notified.isEmpty());
    }

    @Test
    void undoAndRedoDoNothingOnAnEmptyHistory() {
        history.undo();
        history.redo();

        assertTrue(notified.isEmpty());
    }

    @Test
    void labelsDescribeTheNextUndoAndRedo() {
        history.execute(new DeleteCommand(report));
        assertEquals(Optional.of("Delete 'Report'"), history.undoLabel());
        assertEquals(Optional.empty(), history.redoLabel());

        history.undo();
        assertEquals(Optional.empty(), history.undoLabel());
        assertEquals(Optional.of("Delete 'Report'"), history.redoLabel());
    }

    @Test
    void thePlanItselfCannotBeDeleted() {
        assertThrows(IllegalArgumentException.class, () -> new DeleteCommand(plan));
    }
}
