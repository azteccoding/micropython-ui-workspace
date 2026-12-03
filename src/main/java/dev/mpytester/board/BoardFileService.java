package dev.mpytester.board;

import dev.mpytester.process.ProcessResult;
import dev.mpytester.process.ProcessRunner;
import dev.mpytester.python.PythonEnvironmentException;
import dev.mpytester.python.VenvManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Manages the files stored on a MicroPython board, using mpremote.
 *
 * <p>mpremote needs exclusive access to the serial port, so the REPL connection must be
 * closed while any of these methods runs. Every method blocks until the tool finishes.
 */
public final class BoardFileService {

    private static final String LISTING_SCRIPT = "/dev/mpytester/board/list_files.py";
    private static final Duration SHORT_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration TRANSFER_TIMEOUT = Duration.ofMinutes(10);

    private final VenvManager venvManager;
    private final ProcessRunner processRunner;

    public BoardFileService(VenvManager venvManager, ProcessRunner processRunner) {
        this.venvManager = venvManager;
        this.processRunner = processRunner;
    }

    /** Returns every file and directory of the board, parents before their children. */
    public List<BoardFile> listFiles(String port, Consumer<String> log)
            throws BoardFileException, InterruptedException {
        Path script = extractListingScript();
        try {
            ProcessResult result = run(commands(log).runScript(port, script), SHORT_TIMEOUT, line -> { },
                    "Reading the files of the board");
            return BoardFileListingParser.parse(result.output());
        } finally {
            deleteQuietly(script);
        }
    }

    /** Copies files from the computer into a directory of the board. */
    public void upload(String port, List<Path> localFiles, String remoteDirectory, Consumer<String> log)
            throws BoardFileException, InterruptedException {
        runLogged(commands(log).upload(port, localFiles, remoteDirectory), TRANSFER_TIMEOUT, log,
                "Uploading to the board");
    }

    /** Copies a file of the board into a folder of the computer, keeping its name. */
    public Path download(String port, BoardFile file, Path localFolder, Consumer<String> log)
            throws BoardFileException, InterruptedException {
        Path target = localFolder.resolve(file.name());
        runLogged(commands(log).download(port, file.path(), target), TRANSFER_TIMEOUT, log,
                "Downloading from the board");
        return target;
    }

    public void delete(String port, BoardFile file, Consumer<String> log)
            throws BoardFileException, InterruptedException {
        if (file.isRoot()) {
            throw new BoardFileException("The root directory cannot be deleted");
        }
        runLogged(commands(log).delete(port, file), SHORT_TIMEOUT, log, "Deleting " + file.path());
    }

    public void makeDirectory(String port, String remoteDirectory, Consumer<String> log)
            throws BoardFileException, InterruptedException {
        runLogged(commands(log).makeDirectory(port, remoteDirectory), SHORT_TIMEOUT, log,
                "Creating " + remoteDirectory);
    }

    /**
     * Installs a MicroPython library on the board with mip.
     *
     * @param library a micropython-lib name, a {@code github:owner/repo} reference or a GitHub link
     * @throws IllegalArgumentException if the library reference is not valid
     */
    public void installLibrary(String port, String library, Consumer<String> log)
            throws BoardFileException, InterruptedException {
        String spec = MipPackageSpec.normalize(library);
        runLogged(commands(log).installLibrary(port, spec), TRANSFER_TIMEOUT, log, "Installing " + spec);
    }

    // ------------------------------------------------------------------ helpers

    private MpremoteCommands commands(Consumer<String> log) throws BoardFileException, InterruptedException {
        try {
            return new MpremoteCommands(venvManager.ensureReady(log).pythonExecutable());
        } catch (PythonEnvironmentException e) {
            throw new BoardFileException(e.getMessage(), e);
        }
    }

    private void runLogged(List<String> command, Duration timeout, Consumer<String> log, String action)
            throws BoardFileException, InterruptedException {
        log.accept("> " + String.join(" ", command));
        run(command, timeout, log, action);
    }

    private ProcessResult run(List<String> command, Duration timeout, Consumer<String> log, String action)
            throws BoardFileException, InterruptedException {
        try {
            ProcessResult result = processRunner.run(command, timeout, log);
            if (!result.isSuccess()) {
                throw new BoardFileException(action + " failed (mpremote exit code " + result.exitCode() + "): "
                        + lastLine(result.output()));
            }
            return result;
        } catch (IOException e) {
            throw new BoardFileException(action + " failed: " + e.getMessage(), e);
        }
    }

    /** mpremote reports the cause of a failure on its last output line. */
    private static String lastLine(String output) {
        return output.lines().filter(line -> !line.isBlank()).reduce((first, second) -> second).orElse("");
    }

    /** mpremote can only run scripts from disk, so the bundled script is copied to a temporary file. */
    private static Path extractListingScript() throws BoardFileException {
        try (InputStream script = BoardFileService.class.getResourceAsStream(LISTING_SCRIPT)) {
            Path file = Files.createTempFile("mpytester-list-files", ".py");
            Files.copy(Objects.requireNonNull(script, LISTING_SCRIPT), file, StandardCopyOption.REPLACE_EXISTING);
            return file;
        } catch (IOException e) {
            throw new BoardFileException("Could not prepare the listing script: " + e.getMessage(), e);
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            // A leftover temporary file is harmless.
        }
    }
}
