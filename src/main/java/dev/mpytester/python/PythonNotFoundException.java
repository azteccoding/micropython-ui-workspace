package dev.mpytester.python;

/** Thrown when no suitable Python interpreter is installed on the machine. */
public class PythonNotFoundException extends PythonEnvironmentException {

    private static final long serialVersionUID = 1L;

    public PythonNotFoundException() {
        super("Python " + PythonLocator.MINIMUM_VERSION + " or newer was not found on this computer");
    }
}
