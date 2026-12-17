package planner.demo;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javafx.application.Application;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeTableColumn;
import javafx.scene.control.TreeTableRow;
import javafx.scene.control.TreeTableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import planner.application.command.CommandHistory;
import planner.application.command.CreateCommand;
import planner.application.command.DeleteCommand;
import planner.domain.GroupKind;
import planner.domain.Plan;
import planner.domain.PlanGroup;
import planner.domain.PlanItem;
import planner.domain.Task;
import planner.domain.TaskType;
import planner.domain.TemplateRegistry;
import planner.domain.event.PlanEvents;
import planner.domain.factory.PlanItemCreator;
import planner.domain.iterator.TaskFilters;
import planner.domain.state.TaskStatus;
import planner.domain.strategy.ByCourse;
import planner.domain.strategy.Daily;
import planner.domain.strategy.DeadlineFirst;
import planner.domain.strategy.EveryFewDays;
import planner.domain.strategy.MostUrgent;
import planner.domain.strategy.PriorityFirst;
import planner.domain.strategy.SortStrategy;
import planner.domain.strategy.Weekly;

/**
 * A temporary window for the progress demo. It only shows what the domain and the command history
 * can already do, and is not the planned user interface of step 11: that one will reach the model
 * through the facade of step 8. The date is simulated, starting on 18 December 2026.
 */
public final class DemoWindow extends Application {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter LONG_DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH);
    private static final LocalTime DUE_TIME = LocalTime.of(10, 0);
    private static final String PLAN_ORDER = "Plan order";

    private LocalDateTime now = LocalDateTime.of(2026, 12, 18, 10, 0);

    private final Plan plan = new Plan();
    private final PlanEvents events = new PlanEvents();
    private final CommandHistory history = new CommandHistory(events);
    private final TemplateRegistry templates = new TemplateRegistry();

    private final TreeTableView<PlanItem> table = new TreeTableView<>();
    private final TextField titleField = new TextField();
    private final ComboBox<TaskType> typeBox = new ComboBox<>();
    private final ComboBox<PlanGroup> courseBox = new ComboBox<>();
    private final DatePicker dueField = new DatePicker();
    private final MenuButton fromTemplate = new MenuButton("New from template");
    private final Button undoButton = new Button();
    private final Button redoButton = new Button();
    private final ComboBox<String> sortBox = new ComboBox<>();
    private final ComboBox<String> showBox = new ComboBox<>();
    private final TextField searchField = new TextField();
    private final Label today = new Label();
    private final Label message = new Label();
    private final Label planProgress = new Label();

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        addSampleCourses();

        // Observer: the table and the progress label both listen to the plan.
        events.subscribe(item -> refreshTable());
        events.subscribe(item -> planProgress.setText("Whole plan: " + percent(plan) + " done"));

        BorderPane root = new BorderPane(table, toolbars(), null, statusBar(), null);
        setUpTable();
        refreshTable();
        planProgress.setText("Whole plan: " + percent(plan) + " done");
        say("Ready. Select a task, or add one at the top.", false);

        Scene scene = new Scene(root, 1500, 840);
        root.setStyle("-fx-font-size: 16px;");
        stage.setMinWidth(1280);
        stage.setTitle("Task & Study Planner – progress demo");
        stage.setScene(scene);
        stage.show();
    }

    // ---------------------------------------------------------------- sample data

    private void addSampleCourses() {
        PlanGroup patterns = new PlanGroup(GroupKind.COURSE, "Design Patterns", "CS 542");
        PlanGroup algebra = new PlanGroup(GroupKind.COURSE, "Linear Algebra", "MATH 201");
        plan.add(patterns);
        plan.add(algebra);
        patterns.add(create(TaskType.EXAM_PREPARATION, "Final exam", 10));
        patterns.add(create(TaskType.STUDY_SESSION, "Weekly study", 3));
        algebra.add(create(TaskType.ASSIGNMENT, "Homework 3", 4));
    }

    private Task create(TaskType type, String title, int daysFromToday) {
        return PlanItemCreator.forType(type).create(title, now.plusDays(daysFromToday), now);
    }

    // ---------------------------------------------------------------- layout

    private VBox toolbars() {
        titleField.setPromptText("Title");
        titleField.setPrefColumnCount(14);
        typeBox.getItems().setAll(TaskType.values());
        typeBox.setValue(TaskType.EXAM_PREPARATION);
        courseBox.getItems().setAll(plan.groups());
        courseBox.setValue(plan.groups().get(0));
        dueField.setValue(now.toLocalDate().plusDays(14));
        dueField.setPrefWidth(150);
        Button add = button("Add", () -> addTask(false));
        Button addSubtask = button("Add under selected", () -> addTask(true));
        Button newCourse = button("New course or project", this::askForCourse);
        fromTemplate.setDisable(true);

        Button startButton = button("Start", () -> changeState("Started", task -> task.start(now)));
        Button pauseButton = button("Pause", () -> changeState("Paused", Task::pause));
        Button completeButton = button("Complete", () -> changeState("Completed", task -> task.complete(now)));
        Button reopenButton = button("Reopen", () -> changeState("Reopened", task -> task.reopen(now)));
        Button scheduleNext = button("Schedule next", this::scheduleNext);
        Button delete = button("Delete", this::deleteSelected);
        undoButton.setOnAction(e -> undo());
        redoButton.setOnAction(e -> redo());
        Button saveTemplate = button("Save as template", this::saveTemplate);

        sortBox.getItems().setAll(PLAN_ORDER, "Deadline", "Priority", "Course or project", "Most urgent");
        sortBox.setValue(PLAN_ORDER);
        sortBox.setOnAction(e -> refreshTable());
        showBox.getItems().setAll("All tasks", "Unfinished", "Overdue", "In progress", "Completed",
                "Assignments", "Exam preparation");
        showBox.setValue("All tasks");
        showBox.setOnAction(e -> refreshTable());
        searchField.setPromptText("Search, e.g. #exam");
        searchField.setPrefColumnCount(14);
        searchField.textProperty().addListener((o, before, after) -> refreshTable());
        Button nextDay = button("+1 day", this::nextDay);

        VBox bars = new VBox(8,
                row(new Label("New:"), titleField, typeBox, new Label("in"), courseBox, new Label("due"), dueField,
                        add, addSubtask),
                row(new Label("Selected:"), startButton, pauseButton, completeButton, reopenButton, scheduleNext,
                        new Separator(Orientation.VERTICAL), delete, undoButton, redoButton, new Separator(Orientation.VERTICAL), saveTemplate),
                row(new Label("Sort:"), sortBox, new Label("Show:"), showBox, searchField,
                        new Separator(Orientation.VERTICAL), fromTemplate, newCourse, spacer(), today, nextDay));
        bars.setPadding(new Insets(12));
        return bars;
    }

    private HBox statusBar() {
        HBox bar = new HBox(16, message, spacer(), planProgress);
        bar.setPadding(new Insets(10, 12, 10, 12));
        bar.setStyle("-fx-background-color: #eef1f6;");
        return bar;
    }

    private void setUpTable() {
        table.setShowRoot(false);
        table.setColumnResizePolicy(TreeTableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getColumns().setAll(List.of(
                column("Task", 300, PlanItem::title),
                column("Course or project", 200, item -> item.group() == null ? "" : item.group().displayName()),
                column("Type", 140, item -> item instanceof Task task ? task.type().label()
                        : item instanceof PlanGroup group ? group.kind().toString() : ""),
                column("Priority", 100, item -> item instanceof Task task ? capitalized(task.priority().name()) : ""),
                column("Status", 120, item -> item instanceof Task task ? task.status().label() : ""),
                column("Repeats", 130, item -> item instanceof Task task ? describe(task) : ""),
                column("Effort", 80, item -> hours(item.estimatedMinutes())),
                column("Due", 90, item -> item instanceof Task task ? task.deadline().map(DAY::format).orElse("") : ""),
                column("Done", 90, DemoWindow::percent)));
        table.setRowFactory(view -> new TreeTableRow<>() {
            @Override
            protected void updateItem(PlanItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setStyle("");
                } else if (item instanceof PlanGroup) {
                    setStyle("-fx-font-weight: bold;");
                } else if (((Task) item).status() == TaskStatus.OVERDUE) {
                    setStyle("-fx-text-background-color: #b3261e;");
                } else if (((Task) item).isCompleted()) {
                    setStyle("-fx-text-background-color: #6b7280;");
                } else {
                    setStyle("");
                }
            }
        });
    }

    // ---------------------------------------------------------------- actions

    private void askForCourse() {
        ComboBox<GroupKind> kind = new ComboBox<>();
        kind.getItems().setAll(GroupKind.values());
        kind.setValue(GroupKind.COURSE);
        TextField name = new TextField();
        name.setPromptText("e.g. Algorithms");
        Label codeLabel = new Label("Course code");
        TextField code = new TextField();
        code.setPromptText("e.g. CS 412 (optional)");
        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(10);
        form.addRow(0, new Label("Kind"), kind);
        form.addRow(1, new Label("Name"), name);
        form.addRow(2, codeLabel, code);
        // Only courses have a code; a project is just a name.
        kind.setOnAction(e -> {
            boolean course = kind.getValue() == GroupKind.COURSE;
            codeLabel.setVisible(course);
            code.setVisible(course);
        });

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("New course or project");
        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setStyle("-fx-font-size: 16px;");
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            addCourse(kind.getValue(), name.getText(), kind.getValue() == GroupKind.COURSE ? code.getText() : "");
        }
    }

    private void addCourse(GroupKind kind, String name, String code) {
        try {
            PlanGroup group = new PlanGroup(kind, name, code);
            history.execute(new CreateCommand(plan, group));
            courseBox.setValue(group);
            select(group);
            say("Added the " + kind.toString().toLowerCase(Locale.ROOT) + " '" + group.displayName()
                    + "'. New tasks now go into it.  [Composite, Command]", false);
        } catch (IllegalArgumentException e) {
            say("Refused: " + e.getMessage(), true);
        }
    }

    private void addTask(boolean underSelected) {
        PlanItem parent = underSelected ? selectedTask() : courseBox.getValue();
        if (parent == null) {
            if (!underSelected) {
                say("Add a course or project first.", true);
            }
            return;
        }
        LocalDateTime due = dueField.getValue() == null ? null : dueField.getValue().atTime(DUE_TIME);
        if (typeBox.getValue() == TaskType.STUDY_SESSION && due == null) {
            say("Refused: A study session needs a date and time.  [Factory Method]", true);
            return;
        }
        Task task;
        try {
            task = PlanItemCreator.forType(typeBox.getValue()).create(titleField.getText(), due, now);
        } catch (IllegalArgumentException e) {
            say("Refused: " + e.getMessage() + "  [Builder]", true);
            return;
        }
        try {
            task.updateOverdue(now); // a date already in the past makes the new task overdue at once
            history.execute(new CreateCommand(parent, task));
        } catch (IllegalArgumentException | IllegalStateException e) {
            say("Refused: " + e.getMessage(), true);
            return;
        }
        titleField.clear();
        select(task);
        say("Added '" + task.title() + "' under '" + parent.title() + "' with " + task.children().size()
                + " default steps.  [Factory Method]", false);
    }

    /** A repeating task's next occurrence, added beside it as a new task. */
    private void scheduleNext() {
        Task task = selectedTask();
        if (task == null) {
            return;
        }
        if (task.recurrence().isEmpty()) {
            say("'" + task.title() + "' does not repeat. Try 'Weekly study'.", true);
            return;
        }
        Task next = task.nextOccurrence(now).orElseThrow();
        try {
            history.execute(new CreateCommand(task.parent(), next));
        } catch (IllegalArgumentException | IllegalStateException e) {
            say("Refused: " + e.getMessage(), true);
            return;
        }
        select(next);
        say("Scheduled the next '" + task.title() + "' on " + DAY.format(next.deadline().orElseThrow())
                + " (" + describe(task) + ").  [Strategy]", false);
    }

    /** Lifecycle actions go straight to the task: there are no commands for them yet, so they cannot be undone. */
    private void changeState(String done, Consumer<Task> action) {
        Task task = selectedTask();
        if (task == null) {
            return;
        }
        try {
            action.accept(task);
            events.publish(task);
            select(task);
            say(done + " '" + task.title() + "': now " + task.status().label() + ".  [State]", false);
        } catch (IllegalStateException e) {
            say(e.getMessage() + "  [State]", true);
        }
    }

    private void deleteSelected() {
        PlanItem item = selectedItem();
        if (item == null) {
            return;
        }
        history.execute(new DeleteCommand(item));
        say("Deleted '" + item.title() + "' with everything below it. Undo puts it back.  [Command]", false);
    }

    private void undo() {
        String label = history.undoLabel().orElse("");
        history.undo();
        say("Undone: " + label + ".  [Command]", false);
    }

    private void redo() {
        String label = history.redoLabel().orElse("");
        history.redo();
        say("Redone: " + label + ".  [Command]", false);
    }

    private void saveTemplate() {
        Task task = selectedTask();
        if (task == null) {
            return;
        }
        String name = task.title();
        templates.save(name, task, now);
        fromTemplate.getItems().setAll(templates.names().stream().map(this::templateItem).toList());
        fromTemplate.setDisable(false);
        say("Saved '" + name + "' as a template with its " + task.children().size()
                + " steps. Pick a due date, then New from template.  [Prototype]", false);
    }

    private MenuItem templateItem(String name) {
        MenuItem item = new MenuItem(name);
        item.setOnAction(e -> {
            LocalDateTime due = dueField.getValue() == null ? null : dueField.getValue().atTime(DUE_TIME);
            if (courseBox.getValue() == null) {
                say("Add a course or project first.", true);
                return;
            }
            Task copy = templates.create(name, due, now);
            copy.updateOverdue(now);
            history.execute(new CreateCommand(courseBox.getValue(), copy));
            select(copy);
            say("Copied the template '" + name + "'; every date moved by the same amount.  [Prototype]", false);
        });
        return item;
    }

    private void nextDay() {
        now = now.plusDays(1);
        int changed = plan.updateOverdue(now);
        events.publish(plan);
        say("Today is " + LONG_DAY.format(now) + ". " + changed
                + (changed == 1 ? " task changed" : " tasks changed") + " status on its own.  [State]", false);
    }

    // ---------------------------------------------------------------- showing the plan

    private void refreshTable() {
        TreeItem<PlanItem> current = table.getSelectionModel().getSelectedItem();
        PlanItem selected = current == null ? null : current.getValue();
        TreeItem<PlanItem> root = new TreeItem<>(plan);
        Comparator<Task> order = order();
        Predicate<Task> filter = filter();
        if (filter == null) {
            addChildren(root, plan, order);
        } else {
            // Iterator: walk the whole tree and keep only the matching tasks, as a flat list.
            List<Task> found = new ArrayList<>();
            plan.tasks(filter).forEach(found::add);
            if (order != null) {
                found.sort(order);
            }
            found.forEach(task -> root.getChildren().add(new TreeItem<>(task)));
        }
        table.setRoot(root);
        if (selected != null) {
            select(selected);
        }
        // Courses and projects can be added, deleted and brought back by undo, so the choice follows the plan.
        PlanGroup chosen = courseBox.getValue();
        courseBox.getItems().setAll(plan.groups());
        courseBox.setValue(plan.groups().contains(chosen) ? chosen
                : plan.groups().isEmpty() ? null : plan.groups().get(0));
        today.setText("Today: " + LONG_DAY.format(now));
        undoButton.setText(history.undoLabel().map(label -> "Undo " + label).orElse("Undo"));
        undoButton.setDisable(!history.canUndo());
        redoButton.setText(history.redoLabel().map(label -> "Redo " + label).orElse("Redo"));
        redoButton.setDisable(!history.canRedo());
    }

    private static void addChildren(TreeItem<PlanItem> parent, PlanItem item, Comparator<Task> order) {
        List<PlanItem> children = new ArrayList<>(item.children());
        if (order != null && !(item instanceof Plan)) {
            children.sort((a, b) -> order.compare((Task) a, (Task) b));
        }
        for (PlanItem child : children) {
            TreeItem<PlanItem> node = new TreeItem<>(child);
            node.setExpanded(true);
            parent.getChildren().add(node);
            addChildren(node, child, order);
        }
    }

    /** Strategy: the chosen sort policy, or null to keep the order of the plan. */
    private Comparator<Task> order() {
        SortStrategy strategy = switch (sortBox.getValue()) {
            case "Deadline" -> new DeadlineFirst();
            case "Priority" -> new PriorityFirst();
            case "Course or project" -> new ByCourse();
            case "Most urgent" -> new MostUrgent(Clock.fixed(now.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
            default -> null;
        };
        return strategy == null ? null : strategy.comparator()::compare;
    }

    /** The filter for the Show box and the search field, or null to show the whole tree. */
    private Predicate<Task> filter() {
        Predicate<Task> filter = switch (showBox.getValue()) {
            case "Unfinished" -> TaskFilters.unfinished();
            case "Overdue" -> TaskFilters.overdue();
            case "In progress" -> TaskFilters.withStatus(TaskStatus.IN_PROGRESS);
            case "Completed" -> TaskFilters.withStatus(TaskStatus.COMPLETED);
            case "Assignments" -> TaskFilters.ofType(TaskType.ASSIGNMENT);
            case "Exam preparation" -> TaskFilters.ofType(TaskType.EXAM_PREPARATION);
            default -> null;
        };
        String query = searchField.getText();
        if (query == null || query.isBlank()) {
            return filter;
        }
        return filter == null ? TaskFilters.matching(query) : filter.and(TaskFilters.matching(query));
    }

    // ---------------------------------------------------------------- helpers

    private PlanItem selectedItem() {
        TreeItem<PlanItem> item = table.getSelectionModel().getSelectedItem();
        if (item == null) {
            say("Select a row first.", true);
            return null;
        }
        return item.getValue();
    }

    private Task selectedTask() {
        PlanItem item = selectedItem();
        if (item != null && !(item instanceof Task)) {
            say("Select a task, not a course or project.", true);
            return null;
        }
        return (Task) item;
    }

    private void select(PlanItem wanted) {
        for (int row = 0; row < table.getExpandedItemCount(); row++) {
            TreeItem<PlanItem> item = table.getTreeItem(row);
            if (item != null && item.getValue() == wanted) {
                table.getSelectionModel().select(row);
                table.scrollTo(row);
                return;
            }
        }
    }

    private void say(String text, boolean refused) {
        message.setText(text);
        message.setStyle(refused ? "-fx-text-fill: #b3261e; -fx-font-weight: bold;" : "-fx-text-fill: #1f2937;");
    }

    private static TreeTableColumn<PlanItem, String> column(String name, double width, Function<PlanItem, String> value) {
        TreeTableColumn<PlanItem, String> column = new TreeTableColumn<>(name);
        column.setPrefWidth(width);
        column.setSortable(false);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue().getValue())));
        return column;
    }

    private static Button button(String text, Runnable action) {
        Button button = new Button(text);
        button.setOnAction(e -> action.run());
        return button;
    }

    private static HBox row(javafx.scene.Node... nodes) {
        for (javafx.scene.Node node : nodes) {
            if (node instanceof Region region && !(node instanceof TextField)) {
                region.setMinWidth(Region.USE_PREF_SIZE); // never cut a label or button to "..."
            }
        }
        HBox row = new HBox(8, nodes);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    private static String describe(Task task) {
        return task.recurrence().map(DemoWindow::describe).orElse("");
    }

    private static String describe(planner.domain.strategy.RecurrenceRule rule) {
        if (rule instanceof Weekly weekly) {
            return "Weekly, " + weekly.days().stream().sorted()
                    .map(day -> day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                    .collect(Collectors.joining(", "));
        }
        if (rule instanceof EveryFewDays every) {
            return "Every " + every.interval() + " days";
        }
        return rule instanceof Daily ? "Daily" : rule.toString();
    }

    private static String hours(int minutes) {
        if (minutes == 0) {
            return "";
        }
        if (minutes < 60) {
            return minutes + " min";
        }
        return minutes % 60 == 0 ? minutes / 60 + " h" : String.format(Locale.ENGLISH, "%.1f h", minutes / 60.0);
    }

    private static String percent(PlanItem item) {
        return Math.round(item.progress() * 100) + "%";
    }

    private static String capitalized(String name) {
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }
}
