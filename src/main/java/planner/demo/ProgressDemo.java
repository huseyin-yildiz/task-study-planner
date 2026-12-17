package planner.demo;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;
import planner.application.command.CommandHistory;
import planner.application.command.CreateCommand;
import planner.application.command.DeleteCommand;
import planner.domain.GroupKind;
import planner.domain.Plan;
import planner.domain.PlanGroup;
import planner.domain.PlanItem;
import planner.domain.Task;
import planner.domain.TaskType;
import planner.domain.TemplateRegistry;
import planner.domain.event.PlanEvents;
import planner.domain.factory.PlanItemCreator;
import planner.domain.iterator.TaskFilters;
import planner.domain.strategy.ByCourse;
import planner.domain.strategy.DeadlineFirst;
import planner.domain.strategy.MostUrgent;
import planner.domain.strategy.PriorityFirst;
import planner.domain.strategy.SortStrategy;

/**
 * Console walkthrough for the progress presentation, until there is a user interface. It waits for
 * Enter before each scene. The date is fixed, so every run prints the same output.
 */
public final class ProgressDemo {

    private static final LocalDateTime TODAY = LocalDateTime.of(2026, 12, 18, 10, 0);
    private static final LocalDateTime FIVE_DAYS_LATER = TODAY.plusDays(5);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final Scanner keyboard = new Scanner(System.in);
    private final Plan plan = new Plan();
    private final PlanEvents events = new PlanEvents();
    private final CommandHistory history = new CommandHistory(events);
    private final PlanGroup patterns = new PlanGroup(GroupKind.COURSE, "Design Patterns", "CS 542");
    private final PlanGroup algebra = new PlanGroup(GroupKind.COURSE, "Linear Algebra", "MATH 201");
    private final Task exam = create(TaskType.EXAM_PREPARATION, "Final exam", 10);
    private final Task homework = create(TaskType.ASSIGNMENT, "Homework 3", 4);
    private final Task session = create(TaskType.STUDY_SESSION, "Weekly study", 3);

    public static void main(String[] args) {
        new ProgressDemo().run();
    }

    private void run() {
        plan.add(patterns);
        plan.add(algebra);
        events.subscribe(item -> System.out.println("   >> list view refreshed: " + item.title()));
        events.subscribe(item -> System.out.println("   >> progress panel refreshed: " + percent(plan)));

        scene(1, "Add tasks", "Factory Method, Observer");
        history.execute(new CreateCommand(patterns, exam));
        history.execute(new CreateCommand(patterns, session));
        history.execute(new CreateCommand(algebra, homework));
        print(plan);

        scene(2, "A task without a title", "Builder");
        refused(() -> Task.builder("  ").build());

        scene(3, "Finish one step of the exam", "Composite");
        Task notes = (Task) exam.children().get(0);
        notes.start(TODAY);
        notes.complete(TODAY);
        print(patterns);

        scene(4, "Start a task that is already completed", "State");
        refused(() -> notes.start(TODAY));

        scene(5, "Same tasks, different orders", "Strategy");
        Clock clock = Clock.fixed(TODAY.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        for (SortStrategy strategy : List.of(
                new DeadlineFirst(), new PriorityFirst(), new ByCourse(), new MostUrgent(clock))) {
            List<Task> tasks = new ArrayList<>(List.of(exam, session, homework));
            tasks.sort(strategy.comparator());
            System.out.printf("   %-12s %s%n", strategy.label(), tasks);
        }

        scene(6, "Five days pass", "State, Iterator");
        System.out.println(plan.updateOverdue(FIVE_DAYS_LATER) + " tasks became overdue:");
        for (Task task : plan.tasks(TaskFilters.overdue())) {
            System.out.println("   " + task.title() + "  (" + task.group().displayName() + ")");
        }

        scene(7, "Delete the exam, then undo", "Command, Observer");
        history.execute(new DeleteCommand(exam));
        print(patterns);
        pause("Press Enter to undo: " + history.undoLabel().orElseThrow());
        history.undo();
        print(patterns);

        scene(8, "Reuse the exam plan for next term", "Prototype");
        TemplateRegistry templates = new TemplateRegistry();
        templates.save("Exam plan", exam, FIVE_DAYS_LATER);
        print(templates.create("Exam plan", LocalDateTime.of(2027, 4, 12, 10, 0), FIVE_DAYS_LATER));

        System.out.println("\nEnd of the demo.");
    }

    private static Task create(TaskType type, String title, int daysFromToday) {
        return PlanItemCreator.forType(type).create(title, TODAY.plusDays(daysFromToday), TODAY);
    }

    private void scene(int number, String title, String patternNames) {
        pause("Press Enter for scene " + number);
        System.out.println("=== " + number + ". " + title + "  [" + patternNames + "]\n");
    }

    private void pause(String prompt) {
        System.out.print("\n" + prompt + " ... ");
        System.out.flush();
        if (keyboard.hasNextLine()) {
            keyboard.nextLine();
        }
        System.out.println();
    }

    private static void refused(Runnable action) {
        try {
            action.run();
            throw new AssertionError("This action should have been refused.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("   Refused: " + e.getMessage());
        }
    }

    private static void print(PlanItem item) {
        print(item, 0);
    }

    private static void print(PlanItem item, int depth) {
        String name = "   ".repeat(depth) + item.title();
        if (item instanceof Task task) {
            System.out.printf("   %-40s %-12s %-8s %4s%n", name, task.status(),
                    task.deadline().map(DAY::format).orElse(""), percent(task));
        } else {
            System.out.printf("   %-40s %-12s %-8s %4s%n", name, "", "", percent(item));
        }
        for (PlanItem child : item.children()) {
            print(child, depth + 1);
        }
    }

    private static String percent(PlanItem item) {
        return Math.round(item.progress() * 100) + "%";
    }
}
