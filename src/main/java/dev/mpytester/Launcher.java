package dev.mpytester;

import javafx.application.Application;

/**
 * Entry point of the program.
 *
 * <p>The {@code main} method deliberately lives in a class that does not extend
 * {@link Application}: this is what allows JavaFX to be started from the plain class path
 * (a runnable jar or a jpackage image) without configuring the Java module path.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(MicroPythonTesterApp.class, args);
    }
}
