package planner.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import planner.domain.strategy.Weekly;

class TaskBuilderTest {

    private static final LocalDateTime DEADLINE = LocalDateTime.of(2026, 12, 20, 23, 59);

    @Test
    void onlyTheTitleIsRequired() {
        Task task = Task.builder("  Essay draft ").build();

        assertEquals("Essay draft", task.title());
        assertEquals("", task.description());
        assertEquals(Priority.MEDIUM, task.priority());
        assertEquals(0, task.estimatedMinutes());
        assertFalse(task.isCompleted());
        assertTrue(task.deadline().isEmpty());
        assertTrue(task.recurrence().isEmpty());
    }

    @Test
    void buildsEveryOptionalField() {
        Task task = Task.builder("Quiz preparation")
                .description("Chapters 3-5")
                .priority(Priority.HIGH)
                .deadline(DEADLINE)
                .reminderAt(DEADLINE.minusDays(1))
                .recurrence(new Weekly(Set.of(DayOfWeek.MONDAY)))
                .estimatedMinutes(90)
                .tags("exam", "cs542")
                .build();

        assertEquals(Priority.HIGH, task.priority());
        assertEquals(Optional.of(DEADLINE), task.deadline());
        assertEquals(Optional.of(DEADLINE.minusDays(1)), task.reminderAt());
        assertEquals(Optional.of(new Weekly(Set.of(DayOfWeek.MONDAY))), task.recurrence());
        assertEquals(90, task.ownEstimatedMinutes());
        assertEquals(List.of("cs542", "exam"), List.copyOf(task.tags()));
    }

    @Test
    void invalidValuesAreRejectedBeforeTheTaskExists() {
        assertThrows(IllegalArgumentException.class, () -> Task.builder(" ").build());
        assertThrows(IllegalArgumentException.class, () -> Task.builder(null).build());
        assertThrows(IllegalArgumentException.class, () -> Task.builder("x".repeat(121)).build());
        assertThrows(IllegalArgumentException.class, () -> Task.builder("Read").estimatedMinutes(-30).build());
        assertThrows(IllegalArgumentException.class,
                () -> Task.builder("Read").reminderAt(DEADLINE).build(), "reminder without deadline");
        assertThrows(IllegalArgumentException.class,
                () -> Task.builder("Read").deadline(DEADLINE).reminderAt(DEADLINE.plusHours(1)).build());
        assertThrows(IllegalArgumentException.class,
                () -> Task.builder("Gym").recurrence(new Weekly(Set.of(DayOfWeek.FRIDAY))).build(), "repeat without deadline");
    }

    @Test
    void tagsAreNormalizedEvenUnderTurkishLocale() {
        Locale saved = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            Task task = Task.builder("Quiz").tags(" QUIZ ", "#Exam", "", "group work").build();

            assertEquals(List.of("exam", "group-work", "quiz"), List.copyOf(task.tags()));
        } finally {
            Locale.setDefault(saved);
        }
    }

    @Test
    void editRunsTheSameValidation() {
        Task task = Task.builder("Essay").deadline(DEADLINE).build();

        task.edit(task.toBuilder().title("Essay, second draft").priority(Priority.HIGH), DEADLINE.minusDays(3));
        assertEquals("Essay, second draft", task.title());
        assertEquals(Priority.HIGH, task.priority());
        assertEquals(Optional.of(DEADLINE), task.deadline());

        assertThrows(IllegalArgumentException.class, () -> task.edit(task.toBuilder().title(""), DEADLINE.minusDays(3)));
        assertEquals("Essay, second draft", task.title(), "a refused edit changes nothing");
    }
}
