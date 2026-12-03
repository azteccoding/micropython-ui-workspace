package dev.mpytester.ui;

import java.text.MessageFormat;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * Access to the translated user interface texts.
 *
 * <p>Texts live in {@code src/main/resources/dev/mpytester/messages*.properties}; the bundle
 * matching the system language is chosen automatically, falling back to English.
 */
public final class Messages {

    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("dev.mpytester.messages");

    private Messages() {
    }

    /**
     * Returns the text for a key, formatting it with {@link MessageFormat} when arguments are given.
     * A missing key is returned as-is so that the gap is visible on screen instead of crashing.
     */
    public static String get(String key, Object... arguments) {
        try {
            String pattern = BUNDLE.getString(key);
            return arguments.length == 0 ? pattern : MessageFormat.format(pattern, arguments);
        } catch (MissingResourceException e) {
            return "!" + key + "!";
        }
    }
}
