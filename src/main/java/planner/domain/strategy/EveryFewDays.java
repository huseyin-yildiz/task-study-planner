package planner.domain.strategy;

import java.time.LocalDateTime;

/** Repeats at a fixed interval of days. */
public record EveryFewDays(int interval) implements RecurrenceRule {

    public EveryFewDays {
        if (interval < 1) {
            throw new IllegalArgumentException("The interval must be at least one day.");
        }
    }

    @Override
    public LocalDateTime next(LocalDateTime previous) {
        return previous.plusDays(interval);
    }
}
