package dev.mpytester.ui.viewmodel;

import dev.mpytester.serial.DeviceListener;
import dev.mpytester.serial.KnownUsbDevices;
import dev.mpytester.serial.SerialConnection;
import dev.mpytester.serial.SerialConnectionException;
import dev.mpytester.serial.SerialConnectionFactory;
import dev.mpytester.serial.SerialDataListener;
import dev.mpytester.serial.SerialPortInfo;
import dev.mpytester.ui.AppThreads;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * State and behaviour of the board connection: the list of detected USB devices, the selected
 * one and the serial link to it.
 *
 * <p>It is registered as a {@link DeviceListener} of the device monitor; every public method
 * other than {@link #onDevicesChanged} must be called on the UI thread.
 */
public final class DeviceViewModel implements DeviceListener {

    public enum ConnectionState { DISCONNECTED, CONNECTING, CONNECTED }

    private static final Logger LOG = LoggerFactory.getLogger(DeviceViewModel.class);

    private final SerialConnectionFactory connectionFactory;
    private final AppThreads threads;

    private final ObservableList<SerialPortInfo> ports = FXCollections.observableArrayList();
    private final ObjectProperty<SerialPortInfo> selectedPort = new SimpleObjectProperty<>();
    private final BooleanProperty autoConnect = new SimpleBooleanProperty(true);
    private final ReadOnlyObjectWrapper<ConnectionState> state =
            new ReadOnlyObjectWrapper<>(ConnectionState.DISCONNECTED);
    private final ReadOnlyStringWrapper errorMessage = new ReadOnlyStringWrapper("");

    private SerialConnection connection;
    private SerialPortInfo connectedPort;
    private Consumer<byte[]> dataListener = data -> { };
    /** While true another tool (esptool) owns the port and automatic connection is suspended. */
    private boolean exclusiveUse;

    public DeviceViewModel(SerialConnectionFactory connectionFactory, AppThreads threads) {
        this.connectionFactory = connectionFactory;
        this.threads = threads;
    }

    public ObservableList<SerialPortInfo> ports() {
        return ports;
    }

    public ObjectProperty<SerialPortInfo> selectedPortProperty() {
        return selectedPort;
    }

    public BooleanProperty autoConnectProperty() {
        return autoConnect;
    }

    public ReadOnlyObjectProperty<ConnectionState> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /** Message of the last connection error, or an empty string. */
    public ReadOnlyStringProperty errorMessageProperty() {
        return errorMessage.getReadOnlyProperty();
    }

    /** Registers the consumer of the bytes sent by the board; it is invoked on the UI thread. */
    public void setDataListener(Consumer<byte[]> listener) {
        this.dataListener = listener;
    }

    // ------------------------------------------------------------------ device detection

    @Override
    public void onDevicesChanged(List<SerialPortInfo> current, List<SerialPortInfo> added,
                                 List<SerialPortInfo> removed) {
        threads.ui().execute(() -> applyDeviceChange(current, added, removed));
    }

    private void applyDeviceChange(List<SerialPortInfo> current, List<SerialPortInfo> added,
                                   List<SerialPortInfo> removed) {
        SerialPortInfo previousSelection = selectedPort.get();
        ports.setAll(current);

        if (connectedPort != null && removed.contains(connectedPort)) {
            disconnect();
        }
        if (previousSelection != null && current.contains(previousSelection)) {
            selectedPort.set(previousSelection);
        } else {
            selectedPort.set(current.isEmpty() ? null : current.get(0));
        }

        if (!added.isEmpty() && state.get() == ConnectionState.DISCONNECTED && !exclusiveUse) {
            SerialPortInfo newBoard = preferRecognisedBoard(added);
            selectedPort.set(newBoard);
            if (autoConnect.get()) {
                connect();
            }
        }
    }

    /** Among freshly plugged ports, prefers one whose USB chip is typical of MicroPython boards. */
    private static SerialPortInfo preferRecognisedBoard(List<SerialPortInfo> candidates) {
        return candidates.stream()
                .filter(port -> KnownUsbDevices.describe(port).isPresent())
                .findFirst()
                .orElse(candidates.get(0));
    }

    // ------------------------------------------------------------------ connection

    /** Opens the selected port in the background. Does nothing if already connected. */
    public void connect() {
        SerialPortInfo port = selectedPort.get();
        if (port == null || state.get() != ConnectionState.DISCONNECTED) {
            return;
        }
        state.set(ConnectionState.CONNECTING);
        errorMessage.set("");
        threads.background().execute(() -> {
            try {
                SerialConnection opened = connectionFactory.open(port, new ConnectionEvents());
                threads.ui().execute(() -> onConnected(port, opened));
            } catch (SerialConnectionException e) {
                LOG.warn("Could not open {}", port.systemName(), e);
                threads.ui().execute(() -> {
                    state.set(ConnectionState.DISCONNECTED);
                    errorMessage.set(e.getMessage());
                });
            }
        });
    }

    private void onConnected(SerialPortInfo port, SerialConnection opened) {
        connection = opened;
        connectedPort = port;
        state.set(ConnectionState.CONNECTED);
    }

    public void disconnect() {
        if (connection != null) {
            connection.close();
            connection = null;
        }
        connectedPort = null;
        state.set(ConnectionState.DISCONNECTED);
    }

    /** Sends text to the board, encoded as UTF-8. Ignored while disconnected. */
    public void send(String text) {
        if (connection == null) {
            return;
        }
        try {
            connection.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (SerialConnectionException e) {
            reportError(e);
        }
    }

    /** Resets the board through its RTS/EN circuit. The pulse takes a moment, so it runs in the background. */
    public void hardReset() {
        SerialConnection current = connection;
        if (current == null) {
            return;
        }
        threads.background().execute(() -> {
            try {
                current.hardReset();
            } catch (SerialConnectionException e) {
                threads.ui().execute(() -> reportError(e));
            }
        });
    }

    private void reportError(SerialConnectionException e) {
        LOG.warn("Serial error", e);
        errorMessage.set(e.getMessage());
    }

    // ------------------------------------------------------------------ exclusive use

    /**
     * Releases the port so that an external tool can use it, and suspends automatic connection.
     * Must be balanced with {@link #endExclusiveUse(boolean)}.
     */
    public void beginExclusiveUse() {
        exclusiveUse = true;
        disconnect();
    }

    /**
     * Ends the exclusive use started by {@link #beginExclusiveUse()}.
     *
     * @param reconnect whether to open the selected port again
     */
    public void endExclusiveUse(boolean reconnect) {
        exclusiveUse = false;
        if (reconnect) {
            connect();
        }
    }

    /** Forwards the serial reader thread events to the UI thread. */
    private final class ConnectionEvents implements SerialDataListener {

        @Override
        public void onData(byte[] data) {
            threads.ui().execute(() -> dataListener.accept(data));
        }

        @Override
        public void onConnectionLost() {
            threads.ui().execute(DeviceViewModel.this::disconnect);
        }
    }
}
