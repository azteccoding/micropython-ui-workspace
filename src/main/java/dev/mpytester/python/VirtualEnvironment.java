package dev.mpytester.python;

import java.nio.file.Path;

/**
 * A ready-to-use Python virtual environment.
 *
 * @param directory        root folder of the environment
 * @param pythonExecutable interpreter living inside the environment
 */
public record VirtualEnvironment(Path directory, Path pythonExecutable) {
}
