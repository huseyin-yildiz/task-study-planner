package planner.domain;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Predicate;
import planner.domain.iterator.FilteringIterator;
import planner.domain.iterator.TaskIterator;

/**
 * Composite: the plan, its courses and projects, tasks and subtasks share this interface, so
 * progress and effort are computed the same way for a single task and for a whole tree.
 */
public interface PlanItem {

    String id();

    String title();

    PlanItem parent();

    List<PlanItem> children();

    boolean canContain(PlanItem child);

    void add(PlanItem child);

    void add(int index, PlanItem child);

    void remove(PlanItem child);

    /** Share of the work that is done, from 0 to 1. */
    double progress();

    /** Estimated effort of this item and everything below it, in minutes. */
    int estimatedMinutes();

    /** Estimated effort below this item that is not done yet, in minutes. */
    int remainingMinutes();

    /** Moves tasks in this subtree into or out of Overdue; returns how many changed. */
    int updateOverdue(LocalDateTime now);

    /**
     * Prototype: a deep copy of this item and everything below it. Groups and tasks get new ids;
     * copied tasks start again as To Do, created at the given time.
     */
    PlanItem copy(LocalDateTime now);

    default boolean isLeaf() {
        return children().isEmpty();
    }

    default int indexOf(PlanItem child) {
        return children().indexOf(child);
    }

    default boolean isAncestorOf(PlanItem other) {
        for (PlanItem p = other.parent(); p != null; p = p.parent()) {
            if (p == this) {
                return true;
            }
        }
        return false;
    }

    /** The tasks in this subtree, depth first; the item itself comes first if it is a task. */
    default Iterable<Task> tasks() {
        return () -> new TaskIterator(this);
    }

    /** The tasks in this subtree that pass the filter, in the same order as {@link #tasks()}. */
    default Iterable<Task> tasks(Predicate<? super Task> filter) {
        return () -> new FilteringIterator<>(new TaskIterator(this), filter);
    }

    /** The course or project the item belongs to; null for the plan itself. */
    default PlanGroup group() {
        for (PlanItem p = this; p != null; p = p.parent()) {
            if (p instanceof PlanGroup g) {
                return g;
            }
        }
        return null;
    }
}
