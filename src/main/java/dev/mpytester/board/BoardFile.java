package dev.mpytester.board;

/**
 * A file or directory stored on the board.
 *
 * @param path      absolute path using forward slashes, e.g. {@code /lib/umqtt/simple.py}
 * @param directory whether the entry is a directory
 * @param size      size in bytes (zero for directories)
 */
public record BoardFile(String path, boolean directory, long size) {

    public static final String ROOT_PATH = "/";

    /** The root directory of the board's file system. */
    public static BoardFile root() {
        return new BoardFile(ROOT_PATH, true, 0);
    }

    /** Last segment of the path; the root is named {@code /}. */
    public String name() {
        return isRoot() ? ROOT_PATH : path.substring(path.lastIndexOf('/') + 1);
    }

    /** Path of the containing directory; the root is its own parent. */
    public String parentPath() {
        int lastSlash = path.lastIndexOf('/');
        return lastSlash <= 0 ? ROOT_PATH : path.substring(0, lastSlash);
    }

    public boolean isRoot() {
        return ROOT_PATH.equals(path);
    }

    /** The directory new files should go to when this entry is selected: itself or its parent. */
    public String targetDirectory() {
        return directory ? path : parentPath();
    }
}
