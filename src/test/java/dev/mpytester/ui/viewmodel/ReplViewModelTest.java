package dev.mpytester.ui.viewmodel;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mpytester.serial.SerialPortInfo;
import dev.mpytester.ui.AppThreads;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReplViewModelTest {

    private static final SerialPortInfo BOARD = new SerialPortInfo("COM3", "CH340", 0x1A86, 0x7523);

    private FakeSerialConnection connection;
    private ReplViewModel repl;

    @BeforeEach
    void connectToAFakeBoard() {
        DeviceViewModel device = new DeviceViewModel((port, listener) -> {
            connection = new FakeSerialConnection(listener);
            return connection;
        }, AppThreads.sameThread());
        repl = new ReplViewModel(device);
        device.onDevicesChanged(List.of(BOARD), List.of(BOARD), List.of());
    }

    @Test
    void asksForThePromptRightAfterConnecting() {
        assertThat(connection.written()).isEqualTo("\r");
    }

    @Test
    void boardOutputReachesTheTerminalAndNotifiesTheView() {
        AtomicInteger notifications = new AtomicInteger();
        repl.setScreenListener(notifications::incrementAndGet);

        connection.receive("MicroPython v1.29.0 on ESP32\r\n>>> ");

        assertThat(repl.terminal().drainCompletedLines()).isEqualTo("MicroPython v1.29.0 on ESP32\n");
        assertThat(repl.terminal().currentLine()).isEqualTo(">>> ");
        assertThat(notifications).hasValue(1);
    }

    @Test
    void controlActionsSendTheReplControlCharacters() {
        repl.interrupt();
        repl.softReset();
        repl.sendInput("1+1\r");

        assertThat(connection.written()).isEqualTo(ReplViewModel.WAKE_UP_PROMPT + "\u0003\u00041+1\r");
    }

    @Test
    void pastedTextUsesCarriageReturns() {
        repl.paste("a = 1\nprint(a)\n");
        repl.paste(null);

        assertThat(connection.written()).isEqualTo(ReplViewModel.WAKE_UP_PROMPT + "a = 1\rprint(a)\r");
    }

    @Test
    void hardResetReachesTheConnection() {
        repl.hardReset();

        assertThat(connection.hardResets).isEqualTo(1);
    }
}
