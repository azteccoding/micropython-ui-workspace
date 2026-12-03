package dev.mpytester.serial;

/** Receives the events of an open {@link SerialConnection}. Callbacks arrive on the reader thread. */
public interface SerialDataListener {

    /** Bytes sent by the board. The array is owned by the listener. */
    void onData(byte[] data);

    /** The connection was lost, typically because the board was unplugged. */
    void onConnectionLost();
}
