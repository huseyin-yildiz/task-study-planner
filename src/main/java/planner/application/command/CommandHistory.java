package planner.application.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import planner.domain.event.PlanEvents;

/** Invoker: runs commands, remembers them for undo and redo, and announces every change. */
public final class CommandHistory {

    private final PlanEvents events;
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    public CommandHistory(PlanEvents events) {
        this.events = events;
    }

    // In each method the command runs first: if it throws, the history has not changed yet.

    /** Runs a new command. Whatever had been undone before it can no longer be redone. */
    public void execute(Command command) {
        command.execute();
        undoStack.push(command);
        redoStack.clear();
        events.publish(command.item());
    }

    /** Takes back the latest command; does nothing if there is none. */
    public void undo() {
        if (!canUndo()) {
            return;
        }
        Command command = undoStack.peek();
        command.undo();
        redoStack.push(undoStack.pop());
        events.publish(command.item());
    }

    /** Repeats the latest undone command; does nothing if there is none. */
    public void redo() {
        if (!canRedo()) {
            return;
        }
        Command command = redoStack.peek();
        command.execute();
        undoStack.push(redoStack.pop());
        events.publish(command.item());
    }

    public boolean canUndo() {
        return !undoStack.isEmpty();
    }

    public boolean canRedo() {
        return !redoStack.isEmpty();
    }

    public Optional<String> undoLabel() {
        return Optional.ofNullable(undoStack.peek()).map(Command::label);
    }

    public Optional<String> redoLabel() {
        return Optional.ofNullable(redoStack.peek()).map(Command::label);
    }
}
