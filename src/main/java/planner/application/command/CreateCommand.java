package planner.application.command;

import java.util.Objects;
import planner.domain.PlanItem;

/** Adds a new course, project, task or subtask as the last child of its parent. */
public final class CreateCommand implements Command {

    private final PlanItem parent;
    private final PlanItem item;

    public CreateCommand(PlanItem parent, PlanItem item) {
        this.parent = Objects.requireNonNull(parent, "parent");
        this.item = Objects.requireNonNull(item, "item");
    }

    @Override
    public void execute() {
        parent.add(item);
    }

    @Override
    public void undo() {
        parent.remove(item);
    }

    @Override
    public PlanItem item() {
        return item;
    }

    @Override
    public String label() {
        return "Create '" + item.title() + "'";
    }
}
