package planner.domain.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import planner.domain.Plan;
import planner.domain.PlanItem;

class PlanEventsTest {

    private final PlanEvents events = new PlanEvents();
    private final Plan plan = new Plan();

    @Test
    void everySubscriberIsToldWhichItemChanged() {
        List<PlanItem> list = new ArrayList<>();
        List<PlanItem> board = new ArrayList<>();
        events.subscribe(list::add);
        events.subscribe(board::add);

        events.publish(plan);

        assertEquals(List.of(plan), list);
        assertEquals(List.of(plan), board);
    }

    @Test
    void aListenerCanUnsubscribeWhileBeingNotified() {
        List<String> calls = new ArrayList<>();
        PlanListener once = new PlanListener() {
            @Override
            public void planChanged(PlanItem item) {
                calls.add("once");
                events.unsubscribe(this);
            }
        };
        events.subscribe(once);
        events.subscribe(item -> calls.add("always"));

        events.publish(plan);
        events.publish(plan);

        assertEquals(List.of("once", "always", "always"), calls);
    }
}
