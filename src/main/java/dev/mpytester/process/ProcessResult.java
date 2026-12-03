package dev.mpytester.process;

/**
 * Outcome of an external process.
 *
 * @param exitCode exit status reported by the operating system
 * @param output   merged standard output and standard error
 */
public record ProcessResult(int exitCode, String output) {

    public boolean isSuccess() {
        return exitCode == 0;
    }
}
