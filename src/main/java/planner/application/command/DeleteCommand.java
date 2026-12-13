package planner.application.command;

import planner.domain.PlanItem;

/** Deletes an item with everything below it; undo puts it back at its original position. */
public final class DeleteCommand implements Command {

    private final PlanItem item;
    private final PlanItem parent;
    private int index;

    public DeleteCommand(PlanItem item) {
        if (item.parent() == null) {
            throw new IllegalArgumentException("'" + item.title() + "' is not part of a plan, so it cannot be deleted.");
        }
        this.item = item;
        this.parent = item.parent();
    }

    @Override
    public void execute() {
        index = parent.indexOf(item);
        parent.remove(item);
    }

    @Override
    public void undo() {
        parent.add(index, item);
    }

    @Override
    public PlanItem item() {
        return item;
    }

    @Override
    public String label() {
        return "Delete '" + item.title() + "'";
    }
}
