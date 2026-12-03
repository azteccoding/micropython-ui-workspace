package dev.mpytester.firmware;

/** MicroPython ports (board families) the application can list and flash. */
public enum BoardFamily {
    ESP32("ESP32", "esp32"),
    ESP8266("ESP8266", "esp8266");

    private final String displayName;
    private final String portQueryValue;

    BoardFamily(String displayName, String portQueryValue) {
        this.displayName = displayName;
        this.portQueryValue = portQueryValue;
    }

    /** Value of the {@code port} query parameter on micropython.org/download. */
    public String portQueryValue() {
        return portQueryValue;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
