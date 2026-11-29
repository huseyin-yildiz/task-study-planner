package planner.domain.strategy;

import java.time.LocalDateTime;

/** Strategy: decides when a repeating task is due again. */
public interface RecurrenceRule {

    /** The first occurrence after {@code previous}, at the same time of day. */
    LocalDateTime next(LocalDateTime previous);

    /**
     * The first occurrence after {@code previous} that is also later than {@code now}. Occurrences
     * missed in the meantime are skipped, so finishing a task late does not create overdue ones.
     */
    default LocalDateTime nextAfter(LocalDateTime previous, LocalDateTime now) {
        LocalDateTime occurrence = next(previous);
        while (!occurrence.isAfter(now)) {
            occurrence = next(occurrence);
        }
        return occurrence;
    }
}
