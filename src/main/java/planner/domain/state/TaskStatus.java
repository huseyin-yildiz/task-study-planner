package planner.domain.state;

public enum TaskStatus {
    TODO("To Do"), IN_PROGRESS("In Progress"), OVERDUE("Overdue"), COMPLETED("Completed");

    private final String label;

    TaskStatus(String label) {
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
