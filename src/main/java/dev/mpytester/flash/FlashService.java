package dev.mpytester.flash;

import dev.mpytester.flash.FlashListener.Step;
import dev.mpytester.process.ProcessResult;
import dev.mpytester.process.ProcessRunner;
import dev.mpytester.python.PythonEnvironmentException;
import dev.mpytester.python.VenvManager;
import dev.mpytester.python.VirtualEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;

/**
 * Flashes MicroPython firmware with esptool: prepares the Python tools, detects the chip,
 * optionally erases the flash and finally writes the image.
 *
 * <p>The serial port must not be in use (the REPL connection has to be closed) while this
 * service runs, because esptool needs exclusive access to it.
 */
public final class FlashService {

    private static final Duration DETECT_TIMEOUT = Duration.ofSeconds(60);
    private static final Duration ERASE_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration WRITE_TIMEOUT = Duration.ofMinutes(10);

    private final VenvManager venvManager;
    private final ProcessRunner processRunner;

    public FlashService(VenvManager venvManager, ProcessRunner processRunner) {
        this.venvManager = venvManager;
        this.processRunner = processRunner;
    }

    /**
     * Runs the complete flashing workflow, blocking until it finishes.
     *
     * @return the chip family that was flashed
     * @throws FlashException if the tools are unavailable or any esptool step fails
     */
    public ChipFamily flash(FlashRequest request, FlashListener listener)
            throws FlashException, InterruptedException {
        if (!Files.isRegularFile(request.firmware())) {
            throw new FlashException("Firmware file not found: " + request.firmware());
        }

        listener.onStep(Step.PREPARING_TOOLS);
        EsptoolCommands commands = new EsptoolCommands(prepareTools(listener).pythonExecutable());

        ChipFamily chip = request.chip().isPresent()
                ? request.chip().get()
                : detectChip(commands, request.port(), listener);

        if (request.eraseFirst()) {
            listener.onStep(Step.ERASING);
            runEsptool(commands.eraseFlash(request.port(), chip), ERASE_TIMEOUT, listener, "Erasing the flash");
        }

        listener.onStep(Step.WRITING);
        runEsptool(commands.writeFlash(request.port(), chip, request.firmware(), request.baudRate()),
                WRITE_TIMEOUT, listener, "Writing the firmware");
        listener.onProgress(1.0);
        return chip;
    }

    private VirtualEnvironment prepareTools(FlashListener listener) throws FlashException, InterruptedException {
        try {
            return venvManager.ensureReady(listener::onLog);
        } catch (PythonEnvironmentException e) {
            throw new FlashException(e.getMessage(), e);
        }
    }

    private ChipFamily detectChip(EsptoolCommands commands, String port, FlashListener listener)
            throws FlashException, InterruptedException {
        listener.onStep(Step.DETECTING_CHIP);
        ProcessResult result = runEsptool(commands.detectChip(port), DETECT_TIMEOUT, listener, "Detecting the chip");
        String description = EsptoolOutputParser.parseChipDescription(result.output())
                .orElseThrow(() -> new FlashException("esptool did not report the chip type"));
        return ChipFamily.fromChipDescription(description)
                .orElseThrow(() -> new FlashException("Unsupported chip: " + description));
    }

    private ProcessResult runEsptool(List<String> command, Duration timeout, FlashListener listener, String action)
            throws FlashException, InterruptedException {
        listener.onLog("> " + String.join(" ", command));
        try {
            ProcessResult result = processRunner.run(command, timeout, line -> {
                listener.onLog(line);
                EsptoolOutputParser.parseProgress(line).ifPresent(listener::onProgress);
            });
            if (!result.isSuccess()) {
                throw new FlashException(action + " failed (esptool exit code " + result.exitCode() + ")");
            }
            return result;
        } catch (IOException e) {
            throw new FlashException(action + " failed: " + e.getMessage(), e);
        }
    }
}
