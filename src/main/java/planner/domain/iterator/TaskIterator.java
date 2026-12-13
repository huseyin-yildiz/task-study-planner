package planner.domain.iterator;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import planner.domain.PlanItem;
import planner.domain.Task;

/**
 * Iterator: walks the tasks of a subtree depth first, each task before its subtasks and in the
 * order they appear in the plan. The plan and its groups are passed over; only tasks are returned.
 * The tree should not change while it is being walked.
 */
public final class TaskIterator implements Iterator<Task> {

    private final Deque<PlanItem> pending = new ArrayDeque<>();
    private Task next;

    public TaskIterator(PlanItem root) {
        pending.push(root);
    }

    @Override
    public boolean hasNext() {
        while (next == null && !pending.isEmpty()) {
            PlanItem item = pending.pop();
            List<PlanItem> children = item.children();
            // Pushed last to first, so the first child is visited first.
            for (int i = children.size() - 1; i >= 0; i--) {
                pending.push(children.get(i));
            }
            if (item instanceof Task task) {
                next = task;
            }
        }
        return next != null;
    }

    @Override
    public Task next() {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }
        Task task = next;
        next = null;
        return task;
    }
}
