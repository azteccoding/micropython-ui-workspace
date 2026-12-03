package dev.mpytester.flash;

/** Thrown when a flashing step fails. */
public class FlashException extends Exception {

    private static final long serialVersionUID = 1L;

    public FlashException(String message) {
        super(message);
    }

    public FlashException(String message, Throwable cause) {
        super(message, cause);
    }
}
