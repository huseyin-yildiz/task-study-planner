package planner.domain;

import java.time.LocalDateTime;
import java.util.List;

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
