package planner.domain.iterator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.function.Predicate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import planner.domain.GroupKind;
import planner.domain.Plan;
import planner.domain.PlanGroup;
import planner.domain.PlanItem;
import planner.domain.Task;
import planner.domain.TaskType;
import planner.domain.state.TaskStatus;
import planner.domain.strategy.DeadlineFirst;

class TaskIteratorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 9, 0);

    private final Plan plan = new Plan();
    private PlanGroup course;
    private PlanGroup project;
    private Task report;
    private Task draft;
    private Task submit;
    private Task quiz;
    private Task website;

    private static Task task(String title, int daysLeft) {
        return Task.builder(title).deadline(NOW.plusDays(daysLeft)).createdAt(NOW).build();
    }

    @BeforeEach
    void buildPlan() {
        course = new PlanGroup(GroupKind.COURSE, "Software Design Patterns", "CS542");
        project = new PlanGroup(GroupKind.PROJECT, "Personal site", "");
        report = Task.builder("Progress report")
                .type(TaskType.ASSIGNMENT)
                .description("Explain the Interface of each pattern")
                .deadline(NOW.plusDays(15))
                .tags("cs542", "writing")
                .createdAt(NOW)
                .build();
        draft = task("Write the draft", 10);
        submit = task("Submit", 15);
        quiz = task("Quiz 3", 1);
        website = task("Deploy website", 30);
        report.add(draft);
        report.add(submit);
        course.add(report);
        course.add(quiz);
        project.add(website);
        plan.add(course);
        plan.add(project);
    }

    private static List<String> titles(Iterable<Task> tasks) {
        List<String> titles = new ArrayList<>();
        for (Task task : tasks) {
            titles.add(task.title());
        }
        return titles;
    }

    @Test
    void visitsEveryTaskBeforeItsSubtasksInPlanOrder() {
        assertEquals(
                List.of("Progress report", "Write the draft", "Submit", "Quiz 3", "Deploy website"),
                titles(plan.tasks()));
    }

    @Test
    void aSubtreeStartsWithTheTaskItself() {
        assertEquals(List.of("Progress report", "Write the draft", "Submit"), titles(report.tasks()));
        assertEquals(List.of("Submit"), titles(submit.tasks()));
        assertEquals(List.of("Deploy website"), titles(project.tasks()));
    }

    @Test
    void emptySubtreeHasNoTasks() {
        Iterator<Task> tasks = new TaskIterator(new PlanGroup(GroupKind.PROJECT, "Empty", ""));
        assertFalse(tasks.hasNext());
        assertThrows(NoSuchElementException.class, tasks::next);
    }

    @Test
    void filtersByStatusGroupAndType() {
        draft.complete(NOW.plusDays(2));
        plan.updateOverdue(NOW.plusDays(3));

        assertEquals(
                List.of("Progress report", "Submit", "Quiz 3", "Deploy website"),
                titles(plan.tasks(TaskFilters.unfinished())));
        assertEquals(List.of("Quiz 3"), titles(plan.tasks(TaskFilters.overdue())));
        assertEquals(List.of("Write the draft"), titles(plan.tasks(TaskFilters.withStatus(TaskStatus.COMPLETED))));
        assertEquals(List.of("Deploy website"), titles(plan.tasks(TaskFilters.inGroup(project))));
        assertEquals(List.of("Progress report"), titles(plan.tasks(TaskFilters.ofType(TaskType.ASSIGNMENT))));
        assertEquals(
                List.of("Progress report", "Submit"),
                titles(plan.tasks(TaskFilters.inGroup(course).and(TaskFilters.unfinished().and(TaskFilters.overdue().negate())))));
    }

    @Test
    void searchLooksAtTitleDescriptionAndTags() {
        assertEquals(List.of("Write the draft"), titles(plan.tasks(TaskFilters.matching("DRAFT"))));
        assertEquals(List.of("Progress report"), titles(plan.tasks(TaskFilters.matching("interface"))));
        assertEquals(List.of("Progress report"), titles(plan.tasks(TaskFilters.matching("#writing"))));
        assertEquals(List.of("Progress report"), titles(plan.tasks(TaskFilters.matching("report cs542"))));
        assertEquals(List.of(), titles(plan.tasks(TaskFilters.matching("report quiz"))));
        assertEquals(5, titles(plan.tasks(TaskFilters.matching("  "))).size());
    }

    @Test
    void searchIgnoresCaseUnderTurkishLocale() {
        Locale saved = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        try {
            assertEquals(List.of("Progress report"), titles(plan.tasks(TaskFilters.matching("INTERFACE"))));
            assertEquals(List.of("Quiz 3"), titles(plan.tasks(TaskFilters.matching("QUIZ"))));
        } finally {
            Locale.setDefault(saved);
        }
    }

    @Test
    void filteredTasksCanBeSortedWithASortStrategy() {
        List<Task> unfinished = new ArrayList<>();
        plan.tasks(TaskFilters.unfinished()).forEach(unfinished::add);
        unfinished.sort(new DeadlineFirst().comparator());

        assertEquals(List.of("Quiz 3", "Write the draft", "Progress report", "Submit", "Deploy website"), titles(unfinished));
    }

    @Test
    void filteringIteratorWorksForAnyElementType() {
        Predicate<Integer> even = n -> n % 2 == 0;
        Iterator<Integer> numbers = new FilteringIterator<>(List.of(1, 2, 3, 4, 5, 6, 7).iterator(), even);

        assertTrue(numbers.hasNext());
        assertTrue(numbers.hasNext());
        assertEquals(2, numbers.next());
        assertEquals(4, numbers.next());
        assertEquals(6, numbers.next());
        assertFalse(numbers.hasNext());
        assertThrows(NoSuchElementException.class, numbers::next);
    }

    @Test
    void eachCallToTasksStartsAFreshWalk() {
        Iterable<Task> tasks = course.tasks();
        PlanItem first = tasks.iterator().next();
        assertEquals(report, first);
        assertEquals(4, titles(tasks).size());
    }
}
