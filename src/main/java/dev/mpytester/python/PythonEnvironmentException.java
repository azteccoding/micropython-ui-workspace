package dev.mpytester.python;

/** Thrown when the Python virtual environment cannot be created or completed. */
public class PythonEnvironmentException extends Exception {

    private static final long serialVersionUID = 1L;

    public PythonEnvironmentException(String message) {
        super(message);
    }

    public PythonEnvironmentException(String message, Throwable cause) {
        super(message, cause);
    }
}
