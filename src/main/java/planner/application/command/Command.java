package planner.application.command;

import planner.domain.PlanItem;

/** Command: one user action on the plan, together with the way to take it back. */
public interface Command {

    /** Performs the action, also when it is redone. If it throws, the plan must be unchanged. */
    void execute();

    /** Restores the plan to what it was before {@link #execute}. */
    void undo();

    /** The item the action is about. */
    PlanItem item();

    /** A description for the undo and redo menus, such as "Delete 'Final report'". */
    String label();
}
