package planner.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import planner.domain.Priority;

class SortStrategyTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 17, 12, 0);
    private static final SortStrategy MOST_URGENT =
            new MostUrgent(Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    /** Stands in for Task until step 2 adds it. Null means "not set". */
    private record Item(String name, Integer daysLeft, Priority priority, String group, boolean isCompleted)
            implements Sortable {

        @Override
        public Optional<LocalDateTime> deadline() {
            return Optional.ofNullable(daysLeft).map(NOW::plusDays);
        }

        @Override
        public Optional<String> groupName() {
            return Optional.ofNullable(group);
        }
    }

    private static Item item(String name, Integer daysLeft, Priority priority) {
        return new Item(name, daysLeft, priority, null, false);
    }

    private static Item inGroup(String name, Integer daysLeft, String group) {
        return new Item(name, daysLeft, Priority.MEDIUM, group, false);
    }

    private static List<String> sorted(SortStrategy strategy, Item... items) {
        return List.of(items).stream().sorted(strategy.comparator()).map(Item::name).toList();
    }

    @Test
    void deadlineFirstPutsTasksWithoutADeadlineLast() {
        assertEquals(List.of("soon", "later", "none"), sorted(new DeadlineFirst(),
                item("none", null, Priority.URGENT),
                item("later", 5, Priority.HIGH),
                item("soon", 1, Priority.LOW)));
    }

    @Test
    void priorityFirstBreaksTiesByDeadline() {
        assertEquals(List.of("urgent", "high soon", "high later", "low"), sorted(new PriorityFirst(),
                item("low", 1, Priority.LOW),
                item("high later", 5, Priority.HIGH),
                item("urgent", null, Priority.URGENT),
                item("high soon", 2, Priority.HIGH)));
    }

    @Test
    void byCourseIgnoresCaseAndPutsUngroupedTasksLast() {
        assertEquals(List.of("algebra", "design soon", "design later", "ungrouped"), sorted(new ByCourse(),
                inGroup("ungrouped", 1, null),
                inGroup("design later", 5, "Design Patterns"),
                inGroup("design soon", 2, "Design Patterns"),
                inGroup("algebra", 9, "algebra")));
    }

    @Test
    void mostUrgentOrdersOverdueUpcomingUndatedThenCompleted() {
        assertEquals(List.of("overdue", "upcoming", "undated", "done"), sorted(MOST_URGENT,
                new Item("done", -3, Priority.URGENT, null, true),
                item("undated", null, Priority.URGENT),
                item("upcoming", 2, Priority.LOW),
                item("overdue", -1, Priority.LOW)));
    }

    @Test
    void mostUrgentLetsAHigherPriorityOutrankAnEarlierDeadline() {
        assertEquals(List.of("urgent in 3 days", "low tomorrow"), sorted(MOST_URGENT,
                item("low tomorrow", 1, Priority.LOW),
                item("urgent in 3 days", 3, Priority.URGENT)));
    }

    @Test
    void mostUrgentBreaksTiesByPriority() {
        assertEquals(List.of("urgent in 4 days", "low tomorrow"), sorted(MOST_URGENT,
                item("low tomorrow", 1, Priority.LOW),
                item("urgent in 4 days", 4, Priority.URGENT)));
        assertEquals(List.of("high", "low"), sorted(MOST_URGENT,
                item("low", null, Priority.LOW),
                item("high", null, Priority.HIGH)));
    }

    @Test
    void mostUrgentPutsTheMoreImportantOverdueTaskFirst() {
        assertEquals(List.of("high", "low"), sorted(MOST_URGENT,
                item("low", -1, Priority.LOW),
                item("high", -1, Priority.HIGH)));
    }
}
