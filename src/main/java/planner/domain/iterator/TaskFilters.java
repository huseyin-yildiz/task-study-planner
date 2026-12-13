package planner.domain.iterator;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import planner.domain.PlanGroup;
import planner.domain.Task;
import planner.domain.TaskType;
import planner.domain.state.TaskStatus;

/** Filters for {@link FilteringIterator}; combine them with {@link Predicate#and}. */
public final class TaskFilters {

    private TaskFilters() {
    }

    public static Predicate<Task> unfinished() {
        return task -> !task.isCompleted();
    }

    public static Predicate<Task> overdue() {
        return withStatus(TaskStatus.OVERDUE);
    }

    public static Predicate<Task> withStatus(TaskStatus status) {
        Objects.requireNonNull(status, "status");
        return task -> task.status() == status;
    }

    public static Predicate<Task> inGroup(PlanGroup group) {
        Objects.requireNonNull(group, "group");
        return task -> task.group() == group;
    }

    public static Predicate<Task> ofType(TaskType type) {
        Objects.requireNonNull(type, "type");
        return task -> task.type() == type;
    }

    /**
     * Text search, ignoring case. Every word of the query must appear in the title, the
     * description or a tag; "#exam" looks for the tag "exam". A blank query matches every task.
     */
    public static Predicate<Task> matching(String query) {
        List<String> words = query == null || query.isBlank()
                ? List.of()
                : Arrays.stream(normalize(query).split("\\s+"))
                        .map(word -> word.startsWith("#") ? word.substring(1) : word)
                        .filter(word -> !word.isEmpty())
                        .toList();
        return task -> {
            String text = normalize(task.title() + "\n" + task.description() + "\n" + String.join("\n", task.tags()));
            return words.stream().allMatch(text::contains);
        };
    }

    // Locale.ROOT: under a Turkish default locale "INTERFACE" would become "ınterface".
    private static String normalize(String text) {
        return text.strip().toLowerCase(Locale.ROOT);
    }
}
