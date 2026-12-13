package planner.domain;

import java.time.Duration;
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
import planner.domain.state.TaskAction;
import planner.domain.state.TaskState;
import planner.domain.state.TaskStatus;
import planner.domain.strategy.RecurrenceRule;
import planner.domain.strategy.Sortable;

/**
 * A task or subtask. A task with subtasks rolls up their progress and effort. Lifecycle actions
 * are delegated to the current {@link TaskState}, which refuses them or returns the next state.
 */
public final class Task extends AbstractPlanItem implements Sortable {

    public static final int MAX_TITLE_LENGTH = 120;
    public static final int MAX_EFFORT_MINUTES = 1000 * 60;

    private TaskType type;
    private String title;
    private String description;
    private Priority priority;
    private LocalDateTime deadline;
    private LocalDateTime reminderAt;
    private RecurrenceRule recurrence;
    private int estimatedMinutes;
    private Set<String> tags;
    private final LocalDateTime createdAt;
    private TaskState state;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;

    private Task(Builder b) {
        super(b.id);
        copyFields(b);
        createdAt = b.createdAt;
        state = TaskState.of(b.status);
        startedAt = b.startedAt;
        completedAt = b.completedAt;
    }

    public static Builder builder(String title) {
        return new Builder(title);
    }

    private void copyFields(Builder b) {
        type = b.type;
        title = b.title;
        description = b.description;
        priority = b.priority;
        deadline = b.deadline;
        reminderAt = b.reminderAt;
        recurrence = b.recurrence;
        estimatedMinutes = b.estimatedMinutes;
        tags = Collections.unmodifiableSet(new TreeSet<>(b.tags));
    }

    public TaskType type() {
        return type;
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

    public TaskState state() {
        return state;
    }

    public TaskStatus status() {
        return state.status();
    }

    public Optional<LocalDateTime> startedAt() {
        return Optional.ofNullable(startedAt);
    }

    public Optional<LocalDateTime> completedAt() {
        return Optional.ofNullable(completedAt);
    }

    @Override
    public boolean isCompleted() {
        return status() == TaskStatus.COMPLETED;
    }

    @Override
    public Optional<String> groupName() {
        PlanGroup group = group();
        return group == null ? Optional.empty() : Optional.of(group.displayName());
    }

    public boolean allows(TaskAction action) {
        return state.allows(action);
    }

    public boolean isPastDeadline(LocalDateTime now) {
        return deadline != null && now.isAfter(deadline);
    }

    // In each action the state call comes first: if it refuses, nothing has changed yet.

    public void start(LocalDateTime now) {
        state = state.start(this);
        startedAt = now;
    }

    public void pause() {
        state = state.pause(this);
        startedAt = null;
    }

    /** Completes the task and its unfinished subtasks. */
    public void complete(LocalDateTime now) {
        state = state.complete(this);
        completedAt = now;
        for (PlanItem child : children()) {
            Task subtask = (Task) child;
            if (!subtask.isCompleted()) {
                subtask.complete(now);
            }
        }
    }

    /** Reopens the task, and its parent if that was completed: a completed task has no unfinished subtasks. */
    public void reopen(LocalDateTime now) {
        state = state.reopen(this);
        startedAt = null;
        completedAt = null;
        refresh(now);
        if (parent() instanceof Task parentTask && parentTask.isCompleted()) {
            parentTask.reopen(now);
        }
    }

    /** Re-evaluates the time-driven transitions (Overdue); returns true if the state changed. */
    public boolean refresh(LocalDateTime now) {
        TaskState next = state.onTimeChanged(this, now);
        if (next == state) {
            return false;
        }
        state = next;
        return true;
    }

    @Override
    public int updateOverdue(LocalDateTime now) {
        return (refresh(now) ? 1 : 0) + super.updateOverdue(now);
    }

    /** A builder holding the current field values, to be changed and passed to {@link #edit}. */
    public Builder toBuilder() {
        return new Builder(title)
                .type(type)
                .description(description)
                .priority(priority)
                .deadline(deadline)
                .reminderAt(reminderAt)
                .recurrence(recurrence)
                .estimatedMinutes(estimatedMinutes)
                .tags(tags);
    }

    /**
     * Replaces the editable fields after the same validation as build(). The deadline may have
     * moved, so the state is re-evaluated at the given time.
     */
    public void edit(Builder changes, LocalDateTime now) {
        state.require(this, TaskAction.EDIT);
        changes.validate();
        copyFields(changes);
        refresh(now);
    }

    @Override
    public Task copy(LocalDateTime now) {
        Task copy = toBuilder().createdAt(now).build();
        for (PlanItem child : children()) {
            copy.add(child.copy(now));
        }
        return copy;
    }

    /**
     * For a repeating task, a fresh copy due at the first occurrence after now. Occurrences missed
     * in the meantime are skipped. Empty if the task does not repeat.
     */
    public Optional<Task> nextOccurrence(LocalDateTime now) {
        if (recurrence == null) {
            return Optional.empty();
        }
        LocalDateTime next = recurrence.nextAfter(deadline, now);
        Task copy = copy(now);
        copy.shiftDeadlines(Duration.between(deadline, next), now);
        return Optional.of(copy);
    }

    /** Moves the deadline and the reminder of this task and of all its subtasks by the same amount. */
    void shiftDeadlines(Duration offset, LocalDateTime now) {
        if (deadline != null) {
            Builder shifted = toBuilder().deadline(deadline.plus(offset));
            if (reminderAt != null) {
                shifted.reminderAt(reminderAt.plus(offset));
            }
            edit(shifted, now);
        }
        for (PlanItem child : children()) {
            ((Task) child).shiftDeadlines(offset, now);
        }
    }

    @Override
    public boolean canContain(PlanItem child) {
        return child instanceof Task;
    }

    @Override
    public void add(int index, PlanItem child) {
        if (isCompleted() && child instanceof Task subtask && !subtask.isCompleted()) {
            throw new IllegalStateException("Reopen '" + title + "' before adding unfinished subtasks to it.");
        }
        super.add(index, child);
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
        private TaskType type = TaskType.TASK;
        private String title;
        private String description = "";
        private Priority priority = Priority.MEDIUM;
        private LocalDateTime deadline;
        private LocalDateTime reminderAt;
        private RecurrenceRule recurrence;
        private int estimatedMinutes;
        private final Set<String> tags = new LinkedHashSet<>();
        private LocalDateTime createdAt;
        private TaskStatus status = TaskStatus.TODO;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;

        private Builder(String title) {
            this.title = title;
        }

        public Builder id(String value) {
            id = value;
            return this;
        }

        public Builder type(TaskType value) {
            type = value;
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

        /** Lifecycle fields are for restoring a saved task; new tasks start as To Do. */
        public Builder status(TaskStatus value) {
            status = value;
            return this;
        }

        public Builder startedAt(LocalDateTime value) {
            startedAt = value;
            return this;
        }

        public Builder completedAt(LocalDateTime value) {
            completedAt = value;
            return this;
        }

        public Task build() {
            validate();
            validateLifecycle();
            return new Task(this);
        }

        private void validateLifecycle() {
            Objects.requireNonNull(status, "status");
            if (createdAt == null) {
                createdAt = LocalDateTime.now();
            }
            if (status == TaskStatus.TODO && startedAt != null) {
                throw new IllegalArgumentException("A task that is still to do cannot have a start time.");
            }
            if (status != TaskStatus.COMPLETED && completedAt != null) {
                throw new IllegalArgumentException("Only a completed task can have a completion time.");
            }
            if (status == TaskStatus.IN_PROGRESS && startedAt == null) {
                throw new IllegalArgumentException("A task in progress needs a start time.");
            }
            if (status == TaskStatus.COMPLETED && completedAt == null) {
                throw new IllegalArgumentException("A completed task needs a completion time.");
            }
            if (startedAt != null && startedAt.isBefore(createdAt)
                    || completedAt != null && completedAt.isBefore(createdAt)) {
                throw new IllegalArgumentException("Start and completion times cannot be before the creation time.");
            }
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
            Objects.requireNonNull(type, "type");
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
