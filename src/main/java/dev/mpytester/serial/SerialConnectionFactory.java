package dev.mpytester.serial;

/** Opens serial connections. Abstracted so that view models can be tested without hardware. */
@FunctionalInterface
public interface SerialConnectionFactory {

    /**
     * Opens the given port at {@link SerialConnection#REPL_BAUD_RATE}.
     *
     * @throws SerialConnectionException if the port is busy or no longer exists
     */
    SerialConnection open(SerialPortInfo port, SerialDataListener listener) throws SerialConnectionException;
}
