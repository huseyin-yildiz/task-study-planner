package planner.domain.strategy;

import java.util.Comparator;

/** Strategy: decides the order in which tasks are shown. */
public interface SortStrategy {

    /** The name shown to the user. */
    String label();

    /** Tasks that compare as equal keep their current order when a list is sorted. */
    Comparator<Sortable> comparator();
}
