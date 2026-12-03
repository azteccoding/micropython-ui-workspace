package dev.mpytester.serial;

/** An open, bidirectional serial link to a board. */
public interface SerialConnection extends AutoCloseable {

    /** Baud rate of the MicroPython REPL on every official port. */
    int REPL_BAUD_RATE = 115_200;

    void write(byte[] data) throws SerialConnectionException;

    /**
     * Resets the board through the auto-reset circuit found on ESP development boards
     * (the RTS line drives the EN/RESET pin). Boards without that circuit ignore it.
     */
    void hardReset() throws SerialConnectionException;

    boolean isOpen();

    /** Closes the port. Closing an already closed connection has no effect. */
    @Override
    void close();
}
