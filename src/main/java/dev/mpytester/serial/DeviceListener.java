package dev.mpytester.serial;

import java.util.List;

/** Notified by {@link DeviceMonitor} when USB serial devices are plugged or unplugged. */
@FunctionalInterface
public interface DeviceListener {

    /**
     * Called on the monitor thread whenever the set of ports changes.
     *
     * @param current every USB serial port present right now
     * @param added   ports that appeared since the previous notification
     * @param removed ports that disappeared since the previous notification
     */
    void onDevicesChanged(List<SerialPortInfo> current, List<SerialPortInfo> added, List<SerialPortInfo> removed);
}
