package planner.domain.event;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import planner.domain.PlanItem;

/** Subject: keeps the listeners and tells each of them about a change. */
public final class PlanEvents {

    // Copy-on-write, so a listener may unsubscribe while it is being notified.
    private final List<PlanListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(PlanListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    public void unsubscribe(PlanListener listener) {
        listeners.remove(listener);
    }

    public void publish(PlanItem changed) {
        for (PlanListener listener : listeners) {
            listener.planChanged(changed);
        }
    }
}
