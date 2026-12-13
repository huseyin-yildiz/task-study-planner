package planner.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Root of the tree; holds the courses and projects. */
public final class Plan extends AbstractPlanItem {

    public Plan() {
        super("plan");
    }

    @Override
    public String title() {
        return "Plan";
    }

    @Override
    public boolean canContain(PlanItem child) {
        return child instanceof PlanGroup;
    }

    @Override
    public double progress() {
        return rollUp(0);
    }

    @Override
    public int estimatedMinutes() {
        return childrenEstimatedMinutes();
    }

    @Override
    public int remainingMinutes() {
        return childrenRemainingMinutes();
    }

    @Override
    public Plan copy(LocalDateTime now) {
        Plan copy = new Plan();
        for (PlanItem child : children()) {
            copy.add(child.copy(now));
        }
        return copy;
    }

    public List<PlanGroup> groups() {
        List<PlanGroup> groups = new ArrayList<>();
        for (PlanItem child : children()) {
            groups.add((PlanGroup) child);
        }
        return groups;
    }
}
