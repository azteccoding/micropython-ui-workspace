package dev.mpytester.ui.viewmodel;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mpytester.serial.SerialConnectionException;
import dev.mpytester.serial.SerialPortInfo;
import dev.mpytester.ui.AppThreads;
import dev.mpytester.ui.viewmodel.DeviceViewModel.ConnectionState;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The view model runs synchronously here thanks to {@link AppThreads#sameThread()}. */
class DeviceViewModelTest {

    private static final SerialPortInfo BOARD = new SerialPortInfo("COM3", "CH340", 0x1A86, 0x7523);
    private static final SerialPortInfo OTHER_BOARD = new SerialPortInfo("COM4", "CP210x", 0x10C4, 0xEA60);
    private static final SerialPortInfo UNKNOWN_DEVICE = new SerialPortInfo("COM9", "GPS receiver", 0x1546, 0x01A8);

    private final List<FakeSerialConnection> connections = new ArrayList<>();
    private boolean portBusy;
    private final DeviceViewModel viewModel = new DeviceViewModel((port, listener) -> {
        if (portBusy) {
            throw new SerialConnectionException("Could not open " + port.systemName());
        }
        FakeSerialConnection connection = new FakeSerialConnection(listener);
        connections.add(connection);
        return connection;
    }, AppThreads.sameThread());

    private void plug(SerialPortInfo... ports) {
        viewModel.onDevicesChanged(List.of(ports), List.of(ports), List.of());
    }

    private FakeSerialConnection lastConnection() {
        return connections.get(connections.size() - 1);
    }

    @Test
    void connectsAutomaticallyWhenABoardIsPlugged() {
        plug(BOARD);

        assertThat(viewModel.ports()).containsExactly(BOARD);
        assertThat(viewModel.selectedPortProperty().get()).isEqualTo(BOARD);
        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.CONNECTED);
    }

    @Test
    void onlySelectsTheBoardWhenAutoConnectIsOff() {
        viewModel.autoConnectProperty().set(false);

        plug(BOARD);

        assertThat(viewModel.selectedPortProperty().get()).isEqualTo(BOARD);
        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.DISCONNECTED);
        assertThat(connections).isEmpty();
    }

    @Test
    void prefersARecognisedBoardOverOtherSerialDevices() {
        plug(UNKNOWN_DEVICE, BOARD);

        assertThat(viewModel.selectedPortProperty().get()).isEqualTo(BOARD);
    }

    @Test
    void disconnectsWhenTheConnectedBoardIsUnplugged() {
        plug(BOARD);

        viewModel.onDevicesChanged(List.of(), List.of(), List.of(BOARD));

        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.DISCONNECTED);
        assertThat(viewModel.selectedPortProperty().get()).isNull();
        assertThat(lastConnection().isOpen()).isFalse();
    }

    @Test
    void keepsTheCurrentConnectionWhenAnotherBoardAppears() {
        plug(BOARD);

        viewModel.onDevicesChanged(List.of(BOARD, OTHER_BOARD), List.of(OTHER_BOARD), List.of());

        assertThat(viewModel.selectedPortProperty().get()).isEqualTo(BOARD);
        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.CONNECTED);
        assertThat(connections).hasSize(1);
    }

    @Test
    void reportsAPortThatCannotBeOpened() {
        portBusy = true;

        plug(BOARD);

        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.DISCONNECTED);
        assertThat(viewModel.errorMessageProperty().get()).contains("COM3");
    }

    @Test
    void forwardsBoardOutputAndUserInput() {
        List<String> received = new ArrayList<>();
        viewModel.setDataListener(data -> received.add(new String(data)));
        plug(BOARD);

        lastConnection().receive(">>> ");
        viewModel.send("print('ñ')\r");

        assertThat(received).containsExactly(">>> ");
        assertThat(lastConnection().written()).isEqualTo("print('ñ')\r");
    }

    @Test
    void aLostConnectionReturnsToDisconnected() {
        plug(BOARD);

        lastConnection().lose();

        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.DISCONNECTED);
    }

    @Test
    void exclusiveUseReleasesThePortAndSuspendsAutoConnect() {
        plug(BOARD);

        viewModel.beginExclusiveUse();
        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.DISCONNECTED);

        // A native-USB board re-enumerates while it is being flashed: it must not be grabbed.
        viewModel.onDevicesChanged(List.of(), List.of(), List.of(BOARD));
        plug(BOARD);
        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.DISCONNECTED);

        viewModel.endExclusiveUse(true);
        assertThat(viewModel.stateProperty().get()).isEqualTo(ConnectionState.CONNECTED);
        assertThat(connections).hasSize(2);
    }

    @Test
    void hardResetIsDelegatedToTheConnection() {
        plug(BOARD);

        viewModel.hardReset();

        assertThat(lastConnection().hardResets).isEqualTo(1);
    }
}
