package dev.mpytester.python;

import java.util.List;

/**
 * A Python interpreter found on the machine.
 *
 * @param command command prefix that starts the interpreter, e.g. {@code ["py", "-3"]}
 * @param version version reported by the interpreter
 */
public record PythonInstallation(List<String> command, PythonVersion version) {

    public PythonInstallation {
        command = List.copyOf(command);
    }
}
