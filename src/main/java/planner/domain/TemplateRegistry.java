package planner.domain;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Prototype manager: keeps named task templates and hands out deep copies of them. */
public final class TemplateRegistry {

    private final Map<String, Task> templates = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    /**
     * Saves a copy of the task under the name, replacing a template with the same name. Because a
     * copy is kept, later changes to the source task do not change the template.
     */
    public void save(String name, Task source, LocalDateTime now) {
        String key = name == null ? "" : name.strip();
        if (key.isEmpty()) {
            throw new IllegalArgumentException("A template needs a name.");
        }
        templates.put(key, source.copy(now));
    }

    public Set<String> names() {
        return Collections.unmodifiableSet(templates.keySet());
    }

    public boolean remove(String name) {
        return templates.remove(name) != null;
    }

    /**
     * A new task from the template. If a deadline is given, the task gets it and every subtask
     * deadline moves by the same amount, so the spacing between them is kept.
     */
    public Task create(String name, LocalDateTime deadline, LocalDateTime now) {
        Task prototype = templates.get(name);
        if (prototype == null) {
            throw new IllegalArgumentException("There is no template named '" + name + "'.");
        }
        Task task = prototype.copy(now);
        if (deadline != null) {
            if (task.deadline().isPresent()) {
                task.shiftDeadlines(Duration.between(task.deadline().get(), deadline), now);
            } else {
                task.edit(task.toBuilder().deadline(deadline), now);
            }
        }
        return task;
    }
}
