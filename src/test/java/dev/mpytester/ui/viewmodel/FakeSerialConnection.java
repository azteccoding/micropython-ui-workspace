package dev.mpytester.ui.viewmodel;

import dev.mpytester.serial.SerialConnection;
import dev.mpytester.serial.SerialDataListener;
import java.nio.charset.StandardCharsets;

/** In-memory {@link SerialConnection}: records what is written and lets tests inject board output. */
final class FakeSerialConnection implements SerialConnection {

    private final SerialDataListener listener;
    private final StringBuilder written = new StringBuilder();
    private boolean open = true;
    int hardResets;

    FakeSerialConnection(SerialDataListener listener) {
        this.listener = listener;
    }

    /** Simulates the board sending text. */
    void receive(String text) {
        listener.onData(text.getBytes(StandardCharsets.UTF_8));
    }

    /** Simulates the cable being unplugged. */
    void lose() {
        open = false;
        listener.onConnectionLost();
    }

    String written() {
        return written.toString();
    }

    @Override
    public void write(byte[] data) {
        written.append(new String(data, StandardCharsets.UTF_8));
    }

    @Override
    public void hardReset() {
        hardResets++;
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void close() {
        open = false;
    }
}
