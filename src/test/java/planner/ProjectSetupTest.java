package planner;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Confirms that the build runs JUnit 5 tests on a supported Java version. */
class ProjectSetupTest {

    @Test
    void runsOnJava17OrLater() {
        assertTrue(Runtime.version().feature() >= 17);
    }
}
