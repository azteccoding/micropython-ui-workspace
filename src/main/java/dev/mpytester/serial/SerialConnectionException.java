package dev.mpytester.serial;

import java.io.IOException;

/** Thrown when a serial port cannot be opened or written to. */
public class SerialConnectionException extends IOException {

    private static final long serialVersionUID = 1L;

    public SerialConnectionException(String message) {
        super(message);
    }
}
