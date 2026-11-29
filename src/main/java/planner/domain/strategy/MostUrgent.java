package planner.domain.strategy;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;

/**
 * Weighs the time left against the priority, so an urgent task due in four days ranks with a
 * low-priority task due tomorrow. Overdue tasks come first, then upcoming ones, then those without
 * a deadline; completed tasks are always last.
 */
public final class MostUrgent implements SortStrategy {

    private final Clock clock;

    public MostUrgent(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String label() {
        return "Most urgent";
    }

    /** The comparator uses the time at which it was created, so one sort sees a single "now". */
    @Override
    public Comparator<Sortable> comparator() {
        LocalDateTime now = LocalDateTime.now(clock);
        return Comparator.comparing(Sortable::isCompleted)
                .thenComparingDouble(task -> weightedSecondsLeft(task, now))
                .thenComparing(PriorityFirst.BY_PRIORITY);
    }

    private static double weightedSecondsLeft(Sortable task, LocalDateTime now) {
        if (task.deadline().isEmpty()) {
            return Double.POSITIVE_INFINITY;
        }
        double seconds = Duration.between(now, task.deadline().get()).toSeconds();
        int weight = task.priority().ordinal() + 1;
        // Either way, a higher priority moves the task forward: less time left, or more overdue.
        return seconds < 0 ? seconds * weight : seconds / weight;
    }
}
