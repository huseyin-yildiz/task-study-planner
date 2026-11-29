package planner.domain.strategy;

import java.time.LocalDateTime;
import java.util.Comparator;

/** Earliest deadline first; tasks without a deadline come last. */
public final class DeadlineFirst implements SortStrategy {

    static final Comparator<Sortable> BY_DEADLINE =
            Comparator.comparing(task -> task.deadline().orElse(LocalDateTime.MAX));

    @Override
    public String label() {
        return "Deadline";
    }

    @Override
    public Comparator<Sortable> comparator() {
        return BY_DEADLINE;
    }
}
