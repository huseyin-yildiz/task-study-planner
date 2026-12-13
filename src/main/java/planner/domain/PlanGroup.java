package planner.domain;

import java.time.LocalDateTime;
import java.util.Objects;

/** A course or a personal project. */
public final class PlanGroup extends AbstractPlanItem {

    private final GroupKind kind;
    private String title;
    private String code;

    public PlanGroup(GroupKind kind, String title, String code) {
        this(null, kind, title, code);
    }

    public PlanGroup(String id, GroupKind kind, String title, String code) {
        super(id);
        this.kind = Objects.requireNonNull(kind, "kind");
        rename(title, code);
    }

    public void rename(String newTitle, String newCode) {
        String name = newTitle == null ? "" : newTitle.strip();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("A course or project needs a name.");
        }
        title = name;
        code = newCode == null ? "" : newCode.strip();
    }

    public GroupKind kind() {
        return kind;
    }

    @Override
    public String title() {
        return title;
    }

    /** Course code such as "CS 542"; empty for projects without one. */
    public String code() {
        return code;
    }

    public String displayName() {
        return code.isEmpty() ? title : code + " " + title;
    }

    @Override
    public PlanGroup copy(LocalDateTime now) {
        PlanGroup copy = new PlanGroup(kind, title, code);
        for (PlanItem child : children()) {
            copy.add(child.copy(now));
        }
        return copy;
    }

    @Override
    public boolean canContain(PlanItem child) {
        return child instanceof Task;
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
}
