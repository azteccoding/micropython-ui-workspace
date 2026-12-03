package dev.mpytester.board;

/** Thrown when an operation on the board's file system fails. */
public class BoardFileException extends Exception {

    private static final long serialVersionUID = 1L;

    public BoardFileException(String message) {
        super(message);
    }

    public BoardFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
