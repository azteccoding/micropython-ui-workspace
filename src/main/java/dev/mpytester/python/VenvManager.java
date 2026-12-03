package dev.mpytester.python;

import dev.mpytester.platform.HostPlatform;
import dev.mpytester.process.ProcessResult;
import dev.mpytester.process.ProcessRunner;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Creates and maintains the private Python virtual environment of the application.
 *
 * <p>The environment isolates the Python tools the application depends on ({@code esptool}
 * to flash firmware and {@code mpremote} to manage the files of the board) from the user's own Python installation.
 */
public final class VenvManager {

    /** Python packages that must be installed inside the environment. */
    public static final List<String> REQUIRED_PACKAGES = List.of("esptool", "mpremote");

    private static final Duration CREATE_TIMEOUT = Duration.ofMinutes(3);
    private static final Duration PIP_TIMEOUT = Duration.ofMinutes(10);
    private static final Duration QUERY_TIMEOUT = Duration.ofSeconds(60);

    private final HostPlatform platform;
    private final PythonLocator pythonLocator;
    private final ProcessRunner processRunner;
    private final Path venvDirectory;

    public VenvManager(HostPlatform platform, PythonLocator pythonLocator,
                       ProcessRunner processRunner, Path venvDirectory) {
        this.platform = platform;
        this.pythonLocator = pythonLocator;
        this.processRunner = processRunner;
        this.venvDirectory = venvDirectory;
    }

    /**
     * Makes sure the virtual environment exists and contains every required package.
     * The operation is idempotent: steps that are already satisfied are skipped.
     *
     * @param log receives progress messages and the output of the Python tools
     * @throws PythonNotFoundException    if the environment must be created but Python is missing
     * @throws PythonEnvironmentException if any step fails
     */
    public VirtualEnvironment ensureReady(Consumer<String> log)
            throws PythonEnvironmentException, InterruptedException {
        Path venvPython = platform.venvPythonExecutable(venvDirectory);
        try {
            if (!Files.isRegularFile(venvPython)) {
                createEnvironment(log);
            }
            for (String packageName : REQUIRED_PACKAGES) {
                if (!isInstalled(venvPython, packageName)) {
                    install(venvPython, packageName, log);
                }
            }
        } catch (IOException e) {
            throw new PythonEnvironmentException("Could not prepare the Python environment: " + e.getMessage(), e);
        }
        return new VirtualEnvironment(venvDirectory, venvPython);
    }

    private void createEnvironment(Consumer<String> log)
            throws PythonEnvironmentException, IOException, InterruptedException {
        PythonInstallation python = pythonLocator.locate().orElseThrow(PythonNotFoundException::new);
        log.accept("Creating virtual environment with Python " + python.version() + " in " + venvDirectory);

        Files.createDirectories(venvDirectory.getParent());
        List<String> command = new ArrayList<>(python.command());
        command.addAll(List.of("-m", "venv", venvDirectory.toString()));
        requireSuccess(processRunner.run(command, CREATE_TIMEOUT, log), "python -m venv");
    }

    private boolean isInstalled(Path venvPython, String packageName) throws IOException, InterruptedException {
        List<String> command = List.of(venvPython.toString(), "-m", "pip", "show", "--quiet", packageName);
        return processRunner.run(command, QUERY_TIMEOUT).isSuccess();
    }

    private void install(Path venvPython, String packageName, Consumer<String> log)
            throws PythonEnvironmentException, IOException, InterruptedException {
        log.accept("Installing " + packageName + "...");
        List<String> command = List.of(venvPython.toString(), "-m", "pip", "install",
                "--disable-pip-version-check", "--upgrade", packageName);
        requireSuccess(processRunner.run(command, PIP_TIMEOUT, log), "pip install " + packageName);
    }

    private static void requireSuccess(ProcessResult result, String step) throws PythonEnvironmentException {
        if (!result.isSuccess()) {
            throw new PythonEnvironmentException(step + " failed with exit code " + result.exitCode());
        }
    }
}
