package dev.mpytester.platform;

import java.nio.file.Path;
import java.util.List;

/**
 * Everything the application needs to know about the operating system it runs on.
 *
 * <p>All OS-specific knowledge lives behind this interface so that porting the application
 * to another operating system only requires a new implementation (see the {@code linux} and
 * {@code mac} branches), leaving the rest of the code base untouched.
 */
public interface HostPlatform {

    /** Human readable name of the operating system, e.g. {@code "Windows"}. */
    String displayName();

    /** Returns {@code true} when the JVM is actually running on this operating system. */
    boolean isCurrentOperatingSystem();

    /**
     * Commands that may start a system-wide Python 3 interpreter, ordered by preference.
     * Each candidate is a full command prefix, e.g. {@code ["py", "-3"]}.
     */
    List<List<String>> pythonLauncherCandidates();

    /** Location of the Python interpreter inside a virtual environment created by {@code venv}. */
    Path venvPythonExecutable(Path venvDirectory);

    /** Per-user directory where the application may store its data (venv, firmware cache...). */
    Path applicationDataDirectory();

    /**
     * Advice shown to the user when {@code python -m venv} fails, for systems where that has a
     * well-known cause. Empty when there is nothing specific to say.
     */
    default String venvFailureHint() {
        return "";
    }
}
