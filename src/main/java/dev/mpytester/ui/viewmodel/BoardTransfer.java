package dev.mpytester.ui.viewmodel;

import java.nio.file.Path;
import java.util.List;
import javafx.beans.binding.BooleanBinding;

/**
 * Sends files of the computer to the connected board.
 *
 * <p>This is the part of the "Board files" screen the text editor depends on. Keeping it
 * behind an interface lets the editor be unit tested without a board or mpremote.
 */
public interface BoardTransfer {

    /** True when a board is selected and no transfer is running. */
    BooleanBinding readyBinding();

    /**
     * Copies files into a directory of the board, in the background.
     *
     * @param remoteDirectory absolute directory of the board, e.g. {@code /} or {@code /lib}
     * @param onSuccess       runs on the UI thread once the files are on the board
     */
    void upload(List<Path> localFiles, String remoteDirectory, Runnable onSuccess);
}
