package dev.mpytester.firmware;

import java.io.IOException;
import java.util.List;

/** Source of official MicroPython boards and firmware images. */
public interface FirmwareCatalog {

    /** Lists the boards of a family. */
    List<Board> listBoards(BoardFamily family) throws IOException, InterruptedException;

    /** Lists the firmware images available for a board, newest first. */
    List<FirmwareImage> listFirmwareImages(Board board) throws IOException, InterruptedException;
}
