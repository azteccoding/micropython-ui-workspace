package dev.mpytester.platform;

import java.nio.file.Path;

/**
 * Well-known locations inside the application data directory.
 *
 * @param dataDirectory root folder owned by the application
 */
public record AppPaths(Path dataDirectory) {

    public static AppPaths of(HostPlatform platform) {
        return new AppPaths(platform.applicationDataDirectory());
    }

    /** Python virtual environment managed by the application. */
    public Path venvDirectory() {
        return dataDirectory.resolve("venv");
    }

    /** Firmware images downloaded from micropython.org. */
    public Path firmwareCacheDirectory() {
        return dataDirectory.resolve("firmware");
    }

    /** Working copies of the board files opened in the text editor. */
    public Path editorDirectory() {
        return dataDirectory.resolve("editor");
    }
}
