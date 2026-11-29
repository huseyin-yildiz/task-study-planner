package planner.domain.strategy;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Set;

/** Repeats every week on the chosen days. */
public record Weekly(Set<DayOfWeek> days) implements RecurrenceRule {

    public Weekly {
        days = Set.copyOf(days);
        if (days.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one day of the week.");
        }
    }

    @Override
    public LocalDateTime next(LocalDateTime previous) {
        LocalDateTime candidate = previous.plusDays(1);
        while (!days.contains(candidate.getDayOfWeek())) {
            candidate = candidate.plusDays(1);
        }
        return candidate;
    }
}
