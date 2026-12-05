package planner.domain.state;

public enum TaskAction {
    START("start"), PAUSE("pause"), COMPLETE("complete"), REOPEN("reopen"), EDIT("edit");

    private final String verb;

    TaskAction(String verb) {
        this.verb = verb;
    }

    public String verb() {
        return verb;
    }
}
