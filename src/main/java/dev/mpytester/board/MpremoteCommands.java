package dev.mpytester.board;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds command lines for <a href="https://docs.micropython.org/en/latest/reference/mpremote.html">
 * mpremote</a>, MicroPython's official remote control tool.
 *
 * <p>Like esptool, it is started as {@code python -m mpremote} with the interpreter of the
 * application's virtual environment. In mpremote a path that starts with a colon is a path
 * on the board.
 */
public final class MpremoteCommands {

    private static final String REMOTE_PREFIX = ":";

    private final Path pythonExecutable;

    public MpremoteCommands(Path pythonExecutable) {
        this.pythonExecutable = pythonExecutable;
    }

    /** Runs a local script on the board and prints its output. */
    public List<String> runScript(String port, Path script) {
        return command(port, "run", script.toString());
    }

    /** Copies local files into a directory of the board. */
    public List<String> upload(String port, List<Path> localFiles, String remoteDirectory) {
        List<String> command = command(port, "fs", "cp");
        localFiles.forEach(file -> command.add(file.toString()));
        // A trailing slash tells mpremote that the destination is a directory.
        String directory = remoteDirectory.endsWith("/") ? remoteDirectory : remoteDirectory + "/";
        command.add(REMOTE_PREFIX + directory);
        return command;
    }

    /** Copies a file of the board to the computer. */
    public List<String> download(String port, String remoteFile, Path localTarget) {
        return command(port, "fs", "cp", REMOTE_PREFIX + remoteFile, localTarget.toString());
    }

    /** Deletes a file, or a directory with everything inside. */
    public List<String> delete(String port, BoardFile file) {
        return file.directory()
                ? command(port, "fs", "--recursive", "rm", REMOTE_PREFIX + file.path())
                : command(port, "fs", "rm", REMOTE_PREFIX + file.path());
    }

    public List<String> makeDirectory(String port, String remoteDirectory) {
        return command(port, "fs", "mkdir", REMOTE_PREFIX + remoteDirectory);
    }

    /** Installs a MicroPython library on the board with mip (downloaded through the computer). */
    public List<String> installLibrary(String port, String packageSpec) {
        return command(port, "mip", "install", packageSpec);
    }

    private List<String> command(String port, String... arguments) {
        List<String> command = new ArrayList<>(List.of(
                pythonExecutable.toString(), "-m", "mpremote", "connect", port));
        command.addAll(List.of(arguments));
        return command;
    }
}
