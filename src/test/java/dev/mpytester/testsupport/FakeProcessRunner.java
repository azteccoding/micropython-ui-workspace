package dev.mpytester.testsupport;

import dev.mpytester.process.ProcessResult;
import dev.mpytester.process.ProcessRunner;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * {@link ProcessRunner} test double: records every command and answers with a scripted result.
 */
public final class FakeProcessRunner implements ProcessRunner {

    /** Decides the outcome of a command; may throw {@link IOException} like a missing executable would. */
    @FunctionalInterface
    public interface Script {
        ProcessResult answer(List<String> command) throws IOException;
    }

    private final Script script;
    private final List<List<String>> commands = new ArrayList<>();

    public FakeProcessRunner(Script script) {
        this.script = script;
    }

    /** A runner whose commands all succeed with the given output. */
    public static FakeProcessRunner alwaysSucceeding(String output) {
        return new FakeProcessRunner(command -> new ProcessResult(0, output));
    }

    @Override
    public ProcessResult run(List<String> command, Duration timeout, Consumer<String> lineListener)
            throws IOException {
        commands.add(List.copyOf(command));
        ProcessResult result = script.answer(command);
        result.output().lines().forEach(lineListener);
        return result;
    }

    /** Commands received so far, in order. */
    public List<List<String>> commands() {
        return commands;
    }

    /** Commands joined with spaces, convenient for assertions. */
    public List<String> commandLines() {
        return commands.stream().map(command -> String.join(" ", command)).toList();
    }
}
