package planner.domain.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecurrenceRuleTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(2026, 12, 14, 18, 30);

    @Test
    void dailyMovesToTheNextDayAtTheSameTime() {
        assertEquals(MONDAY.plusDays(1), new Daily().next(MONDAY));
    }

    @Test
    void weeklyVisitsEachChosenDayAndThenWrapsToTheNextWeek() {
        RecurrenceRule rule = new Weekly(Set.of(DayOfWeek.MONDAY, DayOfWeek.THURSDAY));
        LocalDateTime thursday = MONDAY.plusDays(3);

        assertEquals(thursday, rule.next(MONDAY));
        assertEquals(MONDAY.plusWeeks(1), rule.next(thursday));
    }

    @Test
    void weeklyOnASingleDayMovesAFullWeek() {
        assertEquals(MONDAY.plusWeeks(1), new Weekly(Set.of(DayOfWeek.MONDAY)).next(MONDAY));
    }

    @Test
    void everyFewDaysMovesByTheInterval() {
        assertEquals(MONDAY.plusDays(3), new EveryFewDays(3).next(MONDAY));
    }

    @Test
    void nextAfterSkipsMissedOccurrencesButKeepsTheRhythm() {
        LocalDateTime now = MONDAY.plusDays(7);

        assertEquals(MONDAY.plusDays(9), new EveryFewDays(3).nextAfter(MONDAY, now));
    }

    @Test
    void nextAfterIsStrictlyLaterThanNow() {
        assertEquals(MONDAY.plusDays(2), new Daily().nextAfter(MONDAY, MONDAY.plusDays(1)));
    }

    @Test
    void nextAfterAnEarlyCompletionIsTheOrdinaryNextOccurrence() {
        assertEquals(MONDAY.plusDays(1), new Daily().nextAfter(MONDAY, MONDAY.minusDays(2)));
    }

    @Test
    void invalidRulesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Weekly(Set.of()));
        assertThrows(IllegalArgumentException.class, () -> new EveryFewDays(0));
    }
}
