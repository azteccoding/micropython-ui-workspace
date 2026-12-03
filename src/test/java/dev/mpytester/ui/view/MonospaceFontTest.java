package dev.mpytester.ui.view;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MonospaceFontTest {

    private static final List<String> PREFERRED = List.of("Consolas", "DejaVu Sans Mono");

    @Test
    void prefersTheFirstInstalledFamily() {
        assertThat(MonospaceFont.firstAvailable(PREFERRED, List.of("Arial", "DejaVu Sans Mono", "Consolas")))
                .isEqualTo("Consolas");
        assertThat(MonospaceFont.firstAvailable(PREFERRED, List.of("Arial", "DejaVu Sans Mono")))
                .isEqualTo("DejaVu Sans Mono");
    }

    @Test
    void fallsBackToTheLogicalMonospacedFamily() {
        assertThat(MonospaceFont.firstAvailable(PREFERRED, List.of("Arial"))).isEqualTo("Monospaced");
    }
}
