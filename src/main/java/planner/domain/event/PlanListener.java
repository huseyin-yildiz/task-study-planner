package planner.domain.event;

import planner.domain.PlanItem;

/** Observer: is told after the plan has changed. */
@FunctionalInterface
public interface PlanListener {

    /** Called after the given item was added, removed or changed. */
    void planChanged(PlanItem item);
}
