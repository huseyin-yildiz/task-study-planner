package planner.domain;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import planner.domain.strategy.RecurrenceRule;
import planner.domain.strategy.Sortable;

/**
 * A task or subtask. A task with subtasks rolls up their progress and effort.
 */
public final class Task extends AbstractPlanItem implements Sortable {

    public static final int MAX_TITLE_LENGTH = 120;
    public static final int MAX_EFFORT_MINUTES = 1000 * 60;

    private String title;
    private String description;
    private Priority priority;
    private LocalDateTime deadline;
    private LocalDateTime reminderAt;
    private RecurrenceRule recurrence;
    private int estimatedMinutes;
    private Set<String> tags;
    private final LocalDateTime createdAt;
    private boolean completed;

    private Task(Builder b) {
        super(b.id);
        copyFields(b);
        createdAt = b.createdAt;
    }

    public static Builder builder(String title) {
        return new Builder(title);
    }

    private void copyFields(Builder b) {
        title = b.title;
        description = b.description;
        priority = b.priority;
        deadline = b.deadline;
        reminderAt = b.reminderAt;
        recurrence = b.recurrence;
        estimatedMinutes = b.estimatedMinutes;
        tags = Collections.unmodifiableSet(new TreeSet<>(b.tags));
    }

    @Override
    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    @Override
    public Priority priority() {
        return priority;
    }

    @Override
    public Optional<LocalDateTime> deadline() {
        return Optional.ofNullable(deadline);
    }

    public Optional<LocalDateTime> reminderAt() {
        return Optional.ofNullable(reminderAt);
    }

    public Optional<RecurrenceRule> recurrence() {
        return Optional.ofNullable(recurrence);
    }

    /** The task's own estimate, without its subtasks. */
    public int ownEstimatedMinutes() {
        return estimatedMinutes;
    }

    public Set<String> tags() {
        return tags;
    }

    public LocalDateTime createdAt() {
        return createdAt;
    }

    @Override
    public boolean isCompleted() {
        return completed;
    }

    public void markCompleted() {
        completed = true;
    }

    @Override
    public Optional<String> groupName() {
        PlanGroup group = group();
        return group == null ? Optional.empty() : Optional.of(group.displayName());
    }

    /** A builder holding the current field values, to be changed and passed to {@link #edit}. */
    public Builder toBuilder() {
        return new Builder(title)
                .description(description)
                .priority(priority)
                .deadline(deadline)
                .reminderAt(reminderAt)
                .recurrence(recurrence)
                .estimatedMinutes(estimatedMinutes)
                .tags(tags);
    }

    /** Replaces the editable fields after the same validation as build(). */
    public void edit(Builder changes) {
        changes.validate();
        copyFields(changes);
    }

    @Override
    public boolean canContain(PlanItem child) {
        return child instanceof Task;
    }

    @Override
    public double progress() {
        if (isCompleted()) {
            return 1.0;
        }
        return isLeaf() ? 0.0 : rollUp(estimatedMinutes);
    }

    @Override
    public int estimatedMinutes() {
        return estimatedMinutes + childrenEstimatedMinutes();
    }

    @Override
    public int remainingMinutes() {
        return isCompleted() ? 0 : estimatedMinutes + childrenRemainingMinutes();
    }

    /** Builder: the title is required, every other field is optional and checked by build(). */
    public static final class Builder {

        private String id;
        private String title;
        private String description = "";
        private Priority priority = Priority.MEDIUM;
        private LocalDateTime deadline;
        private LocalDateTime reminderAt;
        private RecurrenceRule recurrence;
        private int estimatedMinutes;
        private final Set<String> tags = new LinkedHashSet<>();
        private LocalDateTime createdAt;

        private Builder(String title) {
            this.title = title;
        }

        public Builder id(String value) {
            id = value;
            return this;
        }

        public Builder title(String value) {
            title = value;
            return this;
        }

        public Builder description(String value) {
            description = value;
            return this;
        }

        public Builder priority(Priority value) {
            priority = value;
            return this;
        }

        public Builder deadline(LocalDateTime value) {
            deadline = value;
            return this;
        }

        public Builder reminderAt(LocalDateTime value) {
            reminderAt = value;
            return this;
        }

        public Builder recurrence(RecurrenceRule value) {
            recurrence = value;
            return this;
        }

        public Builder estimatedMinutes(int value) {
            estimatedMinutes = value;
            return this;
        }

        public Builder tags(String... values) {
            return tags(Arrays.asList(values));
        }

        public Builder tags(Collection<String> values) {
            tags.clear();
            tags.addAll(values);
            return this;
        }

        public Builder createdAt(LocalDateTime value) {
            createdAt = value;
            return this;
        }

        public Task build() {
            validate();
            if (createdAt == null) {
                createdAt = LocalDateTime.now();
            }
            return new Task(this);
        }

        /** Checks every field and normalizes the text ones; throws IllegalArgumentException. */
        void validate() {
            title = title == null ? "" : title.strip();
            if (title.isEmpty()) {
                throw new IllegalArgumentException("Title is required.");
            }
            if (title.length() > MAX_TITLE_LENGTH) {
                throw new IllegalArgumentException("Title must be at most " + MAX_TITLE_LENGTH + " characters.");
            }
            description = description == null ? "" : description.strip();
            Objects.requireNonNull(priority, "priority");
            if (estimatedMinutes < 0 || estimatedMinutes > MAX_EFFORT_MINUTES) {
                throw new IllegalArgumentException("Estimated effort must be between 0 and 1000 hours.");
            }
            if (reminderAt != null && deadline == null) {
                throw new IllegalArgumentException("A reminder needs a deadline.");
            }
            if (reminderAt != null && reminderAt.isAfter(deadline)) {
                throw new IllegalArgumentException("The reminder must not be after the deadline.");
            }
            if (recurrence != null && deadline == null) {
                throw new IllegalArgumentException("A repeating task needs a deadline to repeat from.");
            }
            Set<String> clean = new LinkedHashSet<>();
            for (String tag : tags) {
                // Locale.ROOT: under a Turkish default locale "QUIZ" would become "quız".
                String t = tag == null ? "" : tag.strip().replaceFirst("^#", "")
                        .toLowerCase(Locale.ROOT).replaceAll("\\s+", "-");
                if (!t.isEmpty()) {
                    clean.add(t);
                }
            }
            tags.clear();
            tags.addAll(clean);
        }
    }
}
