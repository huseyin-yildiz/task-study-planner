package planner.domain;

public enum GroupKind {
    COURSE("Course"), PROJECT("Project");

    private final String label;

    GroupKind(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
