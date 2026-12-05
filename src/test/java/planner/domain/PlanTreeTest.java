package planner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import planner.domain.strategy.ByCourse;
import planner.domain.strategy.DeadlineFirst;

class PlanTreeTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 12, 0);

    private static Task task(String title, int minutes) {
        return Task.builder(title).estimatedMinutes(minutes).createdAt(NOW).build();
    }

    @Test
    void progressIsWeightedByEstimatedEffort() {
        Task homework = task("Homework", 0);
        Task easy = task("Easy part", 60);
        Task hard = task("Hard part", 180);
        homework.add(easy);
        homework.add(hard);

        easy.markCompleted();

        assertEquals(0.25, homework.progress(), 1e-9);
        assertEquals(240, homework.estimatedMinutes());
        assertEquals(180, homework.remainingMinutes());
    }

    @Test
    void itemsWithoutEstimateCountAsOneHour() {
        PlanGroup course = new PlanGroup(GroupKind.COURSE, "Design Patterns", "CS 542");
        Task unestimated = task("Read chapter", 0);
        Task estimated = task("Quiz", 120);
        course.add(unestimated);
        course.add(estimated);

        unestimated.markCompleted();

        assertEquals(60.0 / 180, course.progress(), 1e-9);
    }

    @Test
    void progressRollsUpToTheWholePlan() {
        Plan plan = new Plan();
        PlanGroup course = new PlanGroup(GroupKind.COURSE, "Algorithms", "CS 515");
        PlanGroup project = new PlanGroup(GroupKind.PROJECT, "Website", null);
        plan.add(course);
        plan.add(project);
        Task exam = task("Exam", 120);
        Task subtask = task("Past exams", 120);
        course.add(exam);
        exam.add(subtask);
        project.add(task("Deploy", 60));

        subtask.markCompleted();

        assertEquals(0.5, exam.progress(), 1e-9);
        assertEquals(240.0 * 0.5 / (240 + 60), plan.progress(), 1e-9);
        assertEquals(180, plan.remainingMinutes());
        assertSame(course, subtask.group());
        assertNull(plan.group());
    }

    @Test
    void tasksCanBeOrderedByTheSortStrategies() {
        PlanGroup patterns = new PlanGroup(GroupKind.COURSE, "Design Patterns", "CS 542");
        PlanGroup algorithms = new PlanGroup(GroupKind.COURSE, "Algorithms", "CS 515");
        Task report = Task.builder("Report").deadline(NOW.plusDays(2)).createdAt(NOW).build();
        Task homework = Task.builder("Homework").deadline(NOW.plusDays(5)).createdAt(NOW).build();
        Task reading = Task.builder("Reading").createdAt(NOW).build();
        patterns.add(report);
        algorithms.add(homework);
        algorithms.add(reading);
        List<Task> tasks = new ArrayList<>(List.of(reading, homework, report));

        tasks.sort(new DeadlineFirst().comparator());
        assertEquals(List.of(report, homework, reading), tasks);

        tasks.sort(new ByCourse().comparator());
        assertEquals(List.of(homework, reading, report), tasks);
        assertEquals("CS 542 Design Patterns", report.groupName().orElseThrow());
    }

    @Test
    void invalidStructuresAreRefused() {
        Plan plan = new Plan();
        PlanGroup course = new PlanGroup(GroupKind.COURSE, "Algorithms", "");
        Task parent = task("Parent", 0);
        Task child = task("Child", 0);
        plan.add(course);
        course.add(parent);
        parent.add(child);

        assertThrows(IllegalArgumentException.class, () -> plan.add(task("Loose task", 0)));
        assertThrows(IllegalArgumentException.class, () -> course.add(new PlanGroup(GroupKind.PROJECT, "Nested", "")));
        assertThrows(IllegalStateException.class, () -> course.add(child), "child already has a parent");
        assertThrows(IndexOutOfBoundsException.class, () -> parent.add(5, task("Far", 0)));
        assertThrows(IllegalArgumentException.class, () -> new PlanGroup(GroupKind.COURSE, "  ", "CS 1"));

        course.remove(parent);
        assertNull(parent.parent());
        assertThrows(IllegalArgumentException.class, () -> child.add(parent), "a task cannot go under its own subtask");
        assertThrows(IllegalArgumentException.class, () -> parent.add(parent));
    }
}
