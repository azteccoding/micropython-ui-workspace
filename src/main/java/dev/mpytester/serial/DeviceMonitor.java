package dev.mpytester.serial;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Detects USB serial devices being plugged and unplugged.
 *
 * <p>Java has no portable hot-plug notification, so the monitor polls the port list at a
 * fixed interval and reports the differences. Listing ports is cheap, and a one second
 * interval feels instantaneous to the user.
 */
public final class DeviceMonitor implements AutoCloseable {

    public static final Duration DEFAULT_INTERVAL = Duration.ofSeconds(1);

    private static final Logger LOG = LoggerFactory.getLogger(DeviceMonitor.class);

    private final SerialPortScanner scanner;
    private final Duration interval;
    private final List<DeviceListener> listeners = new CopyOnWriteArrayList<>();
    private List<SerialPortInfo> knownPorts = List.of();
    private ScheduledExecutorService executor;

    public DeviceMonitor(SerialPortScanner scanner) {
        this(scanner, DEFAULT_INTERVAL);
    }

    public DeviceMonitor(SerialPortScanner scanner, Duration interval) {
        this.scanner = scanner;
        this.interval = interval;
    }

    public void addListener(DeviceListener listener) {
        listeners.add(listener);
    }

    /** Starts polling on a background daemon thread. Calling it twice has no effect. */
    public synchronized void start() {
        if (executor != null) {
            return;
        }
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "device-monitor");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleWithFixedDelay(this::pollSafely, 0, interval.toMillis(), TimeUnit.MILLISECONDS);
    }

    @Override
    public synchronized void close() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    /**
     * Scans the ports once and notifies the listeners if anything changed.
     * Exposed so that tests can drive the monitor deterministically.
     */
    public synchronized void poll() {
        List<SerialPortInfo> current = scanner.scan().stream().filter(SerialPortInfo::isUsb).toList();
        List<SerialPortInfo> added = difference(current, knownPorts);
        List<SerialPortInfo> removed = difference(knownPorts, current);
        knownPorts = current;
        if (added.isEmpty() && removed.isEmpty()) {
            return;
        }
        LOG.info("USB serial devices changed: added={} removed={}", added, removed);
        for (DeviceListener listener : listeners) {
            listener.onDevicesChanged(current, added, removed);
        }
    }

    /** A failing scan must never kill the scheduled task, otherwise detection would stop silently. */
    private void pollSafely() {
        try {
            poll();
        } catch (RuntimeException e) {
            LOG.warn("Serial port scan failed", e);
        }
    }

    private static List<SerialPortInfo> difference(List<SerialPortInfo> source, List<SerialPortInfo> toRemove) {
        List<SerialPortInfo> result = new ArrayList<>(source);
        result.removeAll(toRemove);
        return List.copyOf(result);
    }
}
