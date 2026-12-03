package dev.mpytester.process;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/**
 * Runs external commands. Abstracted behind an interface so that the classes driving Python
 * and esptool can be unit tested without spawning real processes.
 */
public interface ProcessRunner {

    /**
     * Runs a command and blocks until it finishes.
     *
     * @param command      executable followed by its arguments
     * @param timeout      maximum time the process may run before it is killed
     * @param lineListener receives every output line as soon as it is produced
     * @return the exit code together with the complete output
     * @throws IOException          if the process cannot be started or exceeds the timeout
     * @throws InterruptedException if the calling thread is interrupted; the process is killed
     */
    ProcessResult run(List<String> command, Duration timeout, Consumer<String> lineListener)
            throws IOException, InterruptedException;

    /** Convenience overload for callers that are not interested in live output. */
    default ProcessResult run(List<String> command, Duration timeout)
            throws IOException, InterruptedException {
        return run(command, timeout, line -> { });
    }
}
