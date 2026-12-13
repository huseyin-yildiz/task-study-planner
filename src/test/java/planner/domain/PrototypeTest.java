package planner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import planner.domain.state.TaskStatus;
import planner.domain.strategy.Weekly;

class PrototypeTest {

    private static final LocalDateTime CREATED = LocalDateTime.of(2026, 12, 1, 9, 0);
    private static final LocalDateTime DEADLINE = LocalDateTime.of(2026, 12, 10, 23, 59);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 5, 10, 0);

    private static Task project() {
        Task project = Task.builder("Term project")
                .priority(Priority.HIGH)
                .deadline(DEADLINE)
                .reminderAt(DEADLINE.minusDays(1))
                .tags("cs542")
                .createdAt(CREATED)
                .build();
        project.add(Task.builder("Proposal").deadline(DEADLINE.minusDays(6)).estimatedMinutes(60).createdAt(CREATED).build());
        project.add(Task.builder("Report").deadline(DEADLINE.minusDays(1)).estimatedMinutes(180).createdAt(CREATED).build());
        return project;
    }

    private static Task child(Task task, int index) {
        return (Task) task.children().get(index);
    }

    @Test
    void copyIsDeepWithNewIdsAndStartsAgainAsToDo() {
        Task source = project();
        child(source, 0).complete(CREATED.plusDays(1));
        child(source, 1).start(CREATED.plusDays(2));

        Task copy = source.copy(NOW);

        assertNotEquals(source.id(), copy.id());
        assertEquals(source.title(), copy.title());
        assertEquals(source.priority(), copy.priority());
        assertEquals(source.deadline(), copy.deadline());
        assertEquals(source.reminderAt(), copy.reminderAt());
        assertEquals(source.tags(), copy.tags());
        assertEquals(NOW, copy.createdAt());
        assertNull(copy.parent());
        assertEquals(2, copy.children().size());
        for (int i = 0; i < 2; i++) {
            Task original = child(source, i);
            Task copied = child(copy, i);
            assertNotSame(original, copied);
            assertNotEquals(original.id(), copied.id());
            assertEquals(original.title(), copied.title());
            assertEquals(original.deadline(), copied.deadline());
            assertEquals(TaskStatus.TODO, copied.status());
            assertTrue(copied.startedAt().isEmpty());
            assertTrue(copied.completedAt().isEmpty());
            assertEquals(copy, copied.parent());
        }
        assertEquals(0.0, copy.progress());
        assertEquals(TaskStatus.COMPLETED, child(source, 0).status());
    }

    @Test
    void groupCopyKeepsKindAndCodeAndCopiesItsTasks() {
        PlanGroup course = new PlanGroup(GroupKind.COURSE, "Software Design Patterns", "CS542");
        course.add(project());
        Plan plan = new Plan();
        plan.add(course);

        Plan planCopy = plan.copy(NOW);
        PlanGroup copy = planCopy.groups().get(0);

        assertNotEquals(course.id(), copy.id());
        assertEquals(GroupKind.COURSE, copy.kind());
        assertEquals("CS542 Software Design Patterns", copy.displayName());
        assertEquals(Optional.of("CS542 Software Design Patterns"), ((Task) copy.children().get(0)).groupName());
        assertEquals(1, course.children().size());
    }

    @Test
    void templateIsNotChangedByLaterEditsOfItsSource() {
        TemplateRegistry templates = new TemplateRegistry();
        Task source = project();
        templates.save("Project", source, NOW);

        source.edit(source.toBuilder().title("Renamed"), NOW);
        source.add(Task.builder("Extra").createdAt(NOW).build());

        Task created = templates.create("project", null, NOW);
        assertEquals("Term project", created.title());
        assertEquals(2, created.children().size());
        assertEquals(Optional.of(DEADLINE), created.deadline());
    }

    @Test
    void templateMovesEveryDeadlineAndReminderBySameAmount() {
        TemplateRegistry templates = new TemplateRegistry();
        templates.save("Project", project(), NOW);
        LocalDateTime newDeadline = LocalDateTime.of(2027, 1, 20, 17, 0);

        Task created = templates.create("Project", newDeadline, NOW);

        assertEquals(Optional.of(newDeadline), created.deadline());
        assertEquals(Optional.of(newDeadline.minusDays(1)), created.reminderAt());
        assertEquals(Optional.of(newDeadline.minusDays(6)), child(created, 0).deadline());
        assertEquals(Optional.of(newDeadline.minusDays(1)), child(created, 1).deadline());
        assertEquals(TaskStatus.TODO, created.status());
    }

    @Test
    void templateWithoutDeadlineTakesTheGivenOne() {
        TemplateRegistry templates = new TemplateRegistry();
        templates.save("Weekly reading", Task.builder("Read chapter").createdAt(CREATED).build(), NOW);

        assertEquals(Optional.of(DEADLINE), templates.create("Weekly reading", DEADLINE, NOW).deadline());
        assertTrue(templates.create("Weekly reading", null, NOW).deadline().isEmpty());
    }

    @Test
    void registryRejectsBlankAndUnknownNames() {
        TemplateRegistry templates = new TemplateRegistry();
        templates.save(" Project ", project(), NOW);

        assertEquals(Set.of("Project"), templates.names());
        assertThrows(IllegalArgumentException.class, () -> templates.save(" ", project(), NOW));
        assertThrows(IllegalArgumentException.class, () -> templates.create("Essay", null, NOW));
        assertTrue(templates.remove("PROJECT"));
        assertTrue(templates.names().isEmpty());
    }

    @Test
    void nextOccurrenceSkipsMissedWeeks() {
        LocalDateTime monday = LocalDateTime.of(2026, 12, 7, 18, 0);
        Task session = Task.builder("Study group")
                .deadline(monday)
                .reminderAt(monday.minusHours(1))
                .recurrence(new Weekly(Set.of(DayOfWeek.MONDAY)))
                .createdAt(CREATED)
                .build();
        session.complete(monday);

        // Two days after the next Monday: that one was missed, so the copy is due the Monday after.
        Task next = session.nextOccurrence(LocalDateTime.of(2026, 12, 16, 9, 0)).orElseThrow();

        LocalDateTime expected = LocalDateTime.of(2026, 12, 21, 18, 0);
        assertEquals(Optional.of(expected), next.deadline());
        assertEquals(Optional.of(expected.minusHours(1)), next.reminderAt());
        assertEquals(session.recurrence(), next.recurrence());
        assertEquals(TaskStatus.TODO, next.status());
        assertEquals(List.of(), next.children());
    }

    @Test
    void taskWithoutRecurrenceHasNoNextOccurrence() {
        assertTrue(project().nextOccurrence(NOW).isEmpty());
    }
}
