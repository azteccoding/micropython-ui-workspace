package dev.mpytester.serial;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DeviceMonitorTest {

    private static final SerialPortInfo CH340 = new SerialPortInfo("COM3", "USB-SERIAL CH340 (COM3)", 0x1A86, 0x7523);
    private static final SerialPortInfo CP210X = new SerialPortInfo("COM4", "CP210x (COM4)", 0x10C4, 0xEA60);
    private static final SerialPortInfo LEGACY = new SerialPortInfo(
            "COM1", "Communications Port (COM1)", SerialPortInfo.NO_USB_ID, SerialPortInfo.NO_USB_ID);

    /** The ports the fake scanner reports; tests mutate it to simulate plugging and unplugging. */
    private List<SerialPortInfo> pluggedPorts = List.of();
    private final List<String> events = new ArrayList<>();
    private DeviceMonitor monitor;

    @BeforeEach
    void setUp() {
        monitor = new DeviceMonitor(() -> pluggedPorts);
        monitor.addListener((current, added, removed) ->
                events.add("current=" + names(current) + " added=" + names(added) + " removed=" + names(removed)));
    }

    private static List<String> names(List<SerialPortInfo> ports) {
        return ports.stream().map(SerialPortInfo::systemName).toList();
    }

    @Test
    void reportsDevicesPresentAtStartup() {
        pluggedPorts = List.of(CH340);

        monitor.poll();

        assertThat(events).containsExactly("current=[COM3] added=[COM3] removed=[]");
    }

    @Test
    void reportsPlugAndUnplug() {
        monitor.poll();
        pluggedPorts = List.of(CH340);
        monitor.poll();
        pluggedPorts = List.of(CH340, CP210X);
        monitor.poll();
        pluggedPorts = List.of(CP210X);
        monitor.poll();

        assertThat(events).containsExactly(
                "current=[COM3] added=[COM3] removed=[]",
                "current=[COM3, COM4] added=[COM4] removed=[]",
                "current=[COM4] added=[] removed=[COM3]");
    }

    @Test
    void staysSilentWhenNothingChanges() {
        pluggedPorts = List.of(CH340);
        monitor.poll();
        monitor.poll();
        monitor.poll();

        assertThat(events).hasSize(1);
    }

    @Test
    void ignoresPortsThatAreNotUsb() {
        pluggedPorts = List.of(LEGACY);

        monitor.poll();

        assertThat(events).isEmpty();
    }
}
