package dev.mpytester.python;

import dev.mpytester.process.ProcessResult;
import dev.mpytester.process.ProcessRunner;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/** Lists, installs and removes packages in the application's virtual environment using pip. */
public final class PipService {

    private static final Duration LIST_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration CHANGE_TIMEOUT = Duration.ofMinutes(10);

    private final VenvManager venvManager;
    private final ProcessRunner processRunner;

    public PipService(VenvManager venvManager, ProcessRunner processRunner) {
        this.venvManager = venvManager;
        this.processRunner = processRunner;
    }

    /** Returns the installed packages sorted by name. */
    public List<InstalledPackage> listPackages() throws PythonEnvironmentException, InterruptedException {
        ProcessResult result = pip(LIST_TIMEOUT, line -> { }, line -> { }, "list", "--format=freeze");
        return parseFreezeOutput(result.output());
    }

    /**
     * Installs (or upgrades) packages.
     *
     * @param requirement what the user typed: package names, version specifiers or a GitHub link
     * @param log         receives the output of pip
     * @throws IllegalArgumentException if the requirement is empty or contains pip options
     */
    public void install(String requirement, Consumer<String> log)
            throws PythonEnvironmentException, InterruptedException {
        List<String> arguments = new ArrayList<>(List.of("install", "--upgrade"));
        arguments.addAll(PackageRequirement.toPipArguments(requirement));
        pip(CHANGE_TIMEOUT, log, log, arguments.toArray(String[]::new));
    }

    public void uninstall(String packageName, Consumer<String> log)
            throws PythonEnvironmentException, InterruptedException {
        pip(CHANGE_TIMEOUT, log, log, "uninstall", "--yes", packageName);
    }

    /** Parses {@code pip list --format=freeze}: one {@code name==version} per line. */
    static List<InstalledPackage> parseFreezeOutput(String output) {
        return output.lines()
                .map(line -> line.split("==", 2))
                .filter(parts -> parts.length == 2 && !parts[0].isBlank())
                .map(parts -> new InstalledPackage(parts[0].trim(), parts[1].trim()))
                .sorted(Comparator.comparing(InstalledPackage::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private ProcessResult pip(Duration timeout, Consumer<String> setupLog, Consumer<String> outputLog,
                              String... pipArguments) throws PythonEnvironmentException, InterruptedException {
        VirtualEnvironment environment = venvManager.ensureReady(setupLog);
        List<String> command = new ArrayList<>(List.of(
                environment.pythonExecutable().toString(), "-m", "pip", "--disable-pip-version-check"));
        command.addAll(List.of(pipArguments));
        try {
            outputLog.accept("> pip " + String.join(" ", pipArguments));
            ProcessResult result = processRunner.run(command, timeout, outputLog);
            if (!result.isSuccess()) {
                throw new PythonEnvironmentException("pip " + pipArguments[0] + " failed (exit code "
                        + result.exitCode() + ")");
            }
            return result;
        } catch (IOException e) {
            throw new PythonEnvironmentException("Could not run pip: " + e.getMessage(), e);
        }
    }
}
