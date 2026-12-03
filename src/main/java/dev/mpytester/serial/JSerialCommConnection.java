package dev.mpytester.serial;

import com.fazecast.jSerialComm.SerialPort;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** {@link SerialConnection} backed by jSerialComm. */
public final class JSerialCommConnection implements SerialConnection {

    private static final Logger LOG = LoggerFactory.getLogger(JSerialCommConnection.class);
    private static final int READ_TIMEOUT_MILLIS = 100;
    private static final int READ_BUFFER_SIZE = 4096;
    private static final int RESET_PULSE_MILLIS = 100;

    private final SerialPort port;
    private final SerialDataListener listener;
    private volatile boolean open;

    private JSerialCommConnection(SerialPort port, SerialDataListener listener) {
        this.port = port;
        this.listener = listener;
    }

    /** Factory method matching {@link SerialConnectionFactory}. */
    public static JSerialCommConnection open(SerialPortInfo info, SerialDataListener listener)
            throws SerialConnectionException {
        SerialPort port = SerialPort.getCommPort(info.systemName());
        port.setComPortParameters(REPL_BAUD_RATE, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
        // Semi-blocking: a read returns as soon as some bytes arrive, or empty after the timeout.
        port.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, READ_TIMEOUT_MILLIS, 0);
        if (!port.openPort()) {
            throw new SerialConnectionException(
                    "Could not open " + info.systemName()
                            + ". It may be in use by another program, or you may lack permission to use it.");
        }
        JSerialCommConnection connection = new JSerialCommConnection(port, listener);
        connection.open = true;
        Thread reader = new Thread(connection::readLoop, "serial-reader-" + info.systemName());
        reader.setDaemon(true);
        reader.start();
        return connection;
    }

    private void readLoop() {
        byte[] buffer = new byte[READ_BUFFER_SIZE];
        while (open) {
            int read = port.readBytes(buffer, buffer.length);
            if (read > 0) {
                listener.onData(Arrays.copyOf(buffer, read));
            } else if (read < 0 || !port.isOpen()) {
                // A negative count means the device vanished (e.g. the cable was unplugged).
                if (open) {
                    LOG.info("Serial port {} was lost", port.getSystemPortName());
                    close();
                    listener.onConnectionLost();
                }
                return;
            }
        }
    }

    @Override
    public void write(byte[] data) throws SerialConnectionException {
        if (!open || port.writeBytes(data, data.length) != data.length) {
            throw new SerialConnectionException("Could not write to " + port.getSystemPortName());
        }
    }

    /**
     * Same sequence esptool uses: with DTR released, pulsing RTS pulls EN low and resets the
     * chip while GPIO0 stays high, so the board boots normally (not into the bootloader).
     * Both lines end asserted, which is neutral for the auto-reset circuit and keeps native
     * USB serial ports (which require DTR) transmitting.
     */
    @Override
    public void hardReset() throws SerialConnectionException {
        if (!open) {
            throw new SerialConnectionException("The port is closed");
        }
        try {
            port.clearDTR();
            port.setRTS();
            Thread.sleep(RESET_PULSE_MILLIS);
            port.clearRTS();
            Thread.sleep(RESET_PULSE_MILLIS);
            port.setDTR();
            port.setRTS();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void close() {
        if (open) {
            open = false;
            port.closePort();
        }
    }
}
