package dev.mpytester.python;

/**
 * A Python package installed in the virtual environment.
 *
 * @param name    distribution name, e.g. {@code esptool}
 * @param version installed version, e.g. {@code 5.7.0}
 */
public record InstalledPackage(String name, String version) {
}
