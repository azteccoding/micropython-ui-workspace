package dev.mpytester.testsupport;

import dev.mpytester.python.PythonLocator;
import dev.mpytester.python.VenvManager;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Builds a {@link VenvManager} over a virtual environment that already "exists" on disk. */
public final class TestVenv {

    private TestVenv() {
    }

    /** Location of the fake interpreter inside {@code directory}. */
    public static Path pythonExecutable(Path directory) {
        return new FakePlatform(directory).venvPythonExecutable(directory.resolve("venv"));
    }

    /**
     * Creates the interpreter file so that the manager considers the environment created;
     * package checks are answered by the given runner.
     */
    public static VenvManager existing(Path directory, FakeProcessRunner runner) {
        FakePlatform platform = new FakePlatform(directory);
        Path python = pythonExecutable(directory);
        try {
            Files.createDirectories(python.getParent());
            if (!Files.exists(python)) {
                Files.createFile(python);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new VenvManager(platform, new PythonLocator(platform, runner), runner, directory.resolve("venv"));
    }
}
