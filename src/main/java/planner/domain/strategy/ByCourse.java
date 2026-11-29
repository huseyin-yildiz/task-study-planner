package planner.domain.strategy;

import java.util.Comparator;

/** Alphabetical by course or project, then by deadline; tasks outside any group come last. */
public final class ByCourse implements SortStrategy {

    private static final Comparator<Sortable> BY_GROUP = Comparator.comparing(
            task -> task.groupName().orElse(null),
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    @Override
    public String label() {
        return "Course";
    }

    @Override
    public Comparator<Sortable> comparator() {
        return BY_GROUP.thenComparing(DeadlineFirst.BY_DEADLINE);
    }
}
