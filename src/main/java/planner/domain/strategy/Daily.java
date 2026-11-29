package planner.domain.strategy;

import java.time.LocalDateTime;

/** Repeats every day. */
public record Daily() implements RecurrenceRule {

    @Override
    public LocalDateTime next(LocalDateTime previous) {
        return previous.plusDays(1);
    }
}
