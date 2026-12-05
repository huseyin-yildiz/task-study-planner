package planner.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Child handling shared by every node of the plan tree. */
public abstract class AbstractPlanItem implements PlanItem {

    /** Weight of an item without an effort estimate when progress is rolled up. */
    static final int DEFAULT_WEIGHT_MINUTES = 60;

    private final String id;
    private PlanItem parent;
    private final List<PlanItem> children = new ArrayList<>();
    private final List<PlanItem> readOnlyChildren = Collections.unmodifiableList(children);

    protected AbstractPlanItem(String id) {
        this.id = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final PlanItem parent() {
        return parent;
    }

    @Override
    public final List<PlanItem> children() {
        return readOnlyChildren;
    }

    @Override
    public final void add(PlanItem child) {
        add(children.size(), child);
    }

    @Override
    public void add(int index, PlanItem child) {
        Objects.requireNonNull(child, "child");
        if (!(child instanceof AbstractPlanItem node)) {
            throw new IllegalArgumentException("Unknown plan item type: " + child.getClass().getName());
        }
        if (!canContain(child)) {
            throw new IllegalArgumentException("'" + child.title() + "' cannot be placed under '" + title() + "'.");
        }
        if (child.parent() != null) {
            throw new IllegalStateException("'" + child.title() + "' already belongs to '" + child.parent().title() + "'.");
        }
        if (child == this || child.isAncestorOf(this)) {
            throw new IllegalArgumentException("'" + child.title() + "' cannot be placed inside itself.");
        }
        if (index < 0 || index > children.size()) {
            throw new IndexOutOfBoundsException(index);
        }
        children.add(index, child);
        node.parent = this;
    }

    @Override
    public void remove(PlanItem child) {
        if (children.remove(child)) {
            ((AbstractPlanItem) child).parent = null;
        }
    }

    /**
     * Effort-weighted average of the children's progress. ownMinutes is the item's own share of
     * the work, which counts as not done until the item itself is done.
     */
    protected final double rollUp(int ownMinutes) {
        double total = ownMinutes;
        double done = 0;
        for (PlanItem child : children) {
            int minutes = child.estimatedMinutes();
            double weight = minutes > 0 ? minutes : DEFAULT_WEIGHT_MINUTES;
            total += weight;
            done += weight * child.progress();
        }
        return total == 0 ? 0 : done / total;
    }

    @Override
    public int updateOverdue(LocalDateTime now) {
        int changed = 0;
        for (PlanItem child : children) {
            changed += child.updateOverdue(now);
        }
        return changed;
    }

    protected final int childrenEstimatedMinutes() {
        int sum = 0;
        for (PlanItem child : children) {
            sum += child.estimatedMinutes();
        }
        return sum;
    }

    protected final int childrenRemainingMinutes() {
        int sum = 0;
        for (PlanItem child : children) {
            sum += child.remainingMinutes();
        }
        return sum;
    }

    @Override
    public String toString() {
        return title();
    }
}
