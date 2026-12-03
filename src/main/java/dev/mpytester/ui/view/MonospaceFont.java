package dev.mpytester.ui.view;

import java.util.List;
import javafx.scene.text.Font;

/**
 * Chooses the console font of the editor.
 *
 * <p>JavaFX style sheets accept a single font family and silently fall back to the
 * proportional system font when it is not installed, so the choice between the preferred
 * console fonts of each operating system has to be made in code.
 */
final class MonospaceFont {

    /** Preferred families, best first: Windows, Windows 11, Ubuntu, other Linux, macOS. */
    private static final List<String> PREFERRED_FAMILIES = List.of(
            "Consolas", "Cascadia Mono", "Ubuntu Mono", "DejaVu Sans Mono", "Liberation Mono", "Menlo");

    /** Logical JavaFX family that always resolves to some fixed-width font. */
    private static final String FALLBACK_FAMILY = "Monospaced";

    private MonospaceFont() {
    }

    /** Returns the first preferred family installed on this computer. */
    static String family() {
        return firstAvailable(PREFERRED_FAMILIES, Font.getFamilies());
    }

    static String firstAvailable(List<String> preferred, List<String> installed) {
        return preferred.stream().filter(installed::contains).findFirst().orElse(FALLBACK_FAMILY);
    }
}
