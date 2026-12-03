package dev.mpytester.flash;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.mpytester.flash.FlashListener.Step;
import dev.mpytester.process.ProcessResult;
import dev.mpytester.testsupport.FakeProcessRunner;
import dev.mpytester.testsupport.TestVenv;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FlashServiceTest {

    private static final String FLASH_ID_OUTPUT = "Chip type:          ESP32-D0WD-V3 (revision v3.1)";

    @TempDir
    Path directory;

    private Path venvPython;
    private Path firmware;
    private final RecordingListener listener = new RecordingListener();

    @BeforeEach
    void setUp() throws Exception {
        venvPython = TestVenv.pythonExecutable(directory);
        firmware = Files.writeString(directory.resolve("ESP32_GENERIC-20260824-v1.29.0.bin"), "image");
    }

    private FlashService serviceWith(FakeProcessRunner runner) {
        return new FlashService(TestVenv.existing(directory, runner), runner);
    }

    /** The commands sent to esptool, leaving out the environment checks that precede them. */
    private static List<String> esptoolCommands(FakeProcessRunner runner) {
        return runner.commandLines().stream().filter(line -> line.contains("-m esptool")).toList();
    }

    private FlashRequest request(Optional<ChipFamily> chip, boolean erase) {
        return new FlashRequest("COM3", firmware, chip, erase, 460_800);
    }

    @Test
    void detectsTheChipErasesAndWrites() throws Exception {
        FakeProcessRunner runner = new FakeProcessRunner(command ->
                new ProcessResult(0, command.contains("flash-id") ? FLASH_ID_OUTPUT : "Writing... (50 %)"));

        ChipFamily flashed = serviceWith(runner).flash(request(Optional.empty(), true), listener);

        String esptool = venvPython + " -m esptool --port COM3 ";
        assertThat(flashed).isEqualTo(ChipFamily.ESP32);
        assertThat(esptoolCommands(runner)).containsExactly(
                esptool + "flash-id",
                esptool + "--chip esp32 erase-flash",
                esptool + "--chip esp32 --baud 460800 write-flash 0x1000 " + firmware);
        assertThat(listener.steps).containsExactly(
                Step.PREPARING_TOOLS, Step.DETECTING_CHIP, Step.ERASING, Step.WRITING);
        assertThat(listener.progress).contains(0.5).endsWith(1.0);
    }

    @Test
    void skipsDetectionAndEraseWhenNotRequested() throws Exception {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");

        serviceWith(runner).flash(request(Optional.of(ChipFamily.ESP32_C3), false), listener);

        assertThat(listener.steps).containsExactly(Step.PREPARING_TOOLS, Step.WRITING);
        assertThat(esptoolCommands(runner).get(0)).contains("--chip esp32c3").contains("write-flash 0x0");
    }

    @Test
    void failsWhenEsptoolReturnsAnError() {
        FakeProcessRunner runner = new FakeProcessRunner(command ->
                new ProcessResult(command.contains("write-flash") ? 2 : 0, "A fatal error occurred"));

        assertThatThrownBy(() -> serviceWith(runner).flash(request(Optional.of(ChipFamily.ESP32), false), listener))
                .isInstanceOf(FlashException.class)
                .hasMessageContaining("exit code 2");
    }

    @Test
    void failsWhenTheChipIsNotSupported() {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("Chip type:          ESP32-C61");

        assertThatThrownBy(() -> serviceWith(runner).flash(request(Optional.empty(), false), listener))
                .isInstanceOf(FlashException.class)
                .hasMessageContaining("Unsupported chip");
    }

    @Test
    void failsEarlyWhenTheFirmwareFileIsMissing() {
        FakeProcessRunner runner = FakeProcessRunner.alwaysSucceeding("");
        FlashRequest request = new FlashRequest("COM3", directory.resolve("missing.bin"), Optional.empty(), false, 460_800);

        assertThatThrownBy(() -> serviceWith(runner).flash(request, listener)).isInstanceOf(FlashException.class);
        assertThat(runner.commands()).isEmpty();
    }

    private static final class RecordingListener implements FlashListener {
        final List<Step> steps = new ArrayList<>();
        final List<Double> progress = new ArrayList<>();

        @Override
        public void onStep(Step step) {
            steps.add(step);
        }

        @Override
        public void onLog(String line) {
            // not asserted
        }

        @Override
        public void onProgress(double fraction) {
            progress.add(fraction);
        }
    }
}
