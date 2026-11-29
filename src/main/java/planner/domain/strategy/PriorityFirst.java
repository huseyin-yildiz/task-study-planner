package planner.domain.strategy;

import java.util.Comparator;

/** Highest priority first; equal priorities are ordered by deadline. */
public final class PriorityFirst implements SortStrategy {

    static final Comparator<Sortable> BY_PRIORITY = Comparator.comparing(Sortable::priority).reversed();

    @Override
    public String label() {
        return "Priority";
    }

    @Override
    public Comparator<Sortable> comparator() {
        return BY_PRIORITY.thenComparing(DeadlineFirst.BY_DEADLINE);
    }
}
