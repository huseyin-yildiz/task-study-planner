package planner.domain;

public enum TaskType {
    TASK("Task"),
    ASSIGNMENT("Assignment"),
    EXAM_PREPARATION("Exam preparation"),
    READING("Reading"),
    STUDY_SESSION("Study session");

    private final String label;

    TaskType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
