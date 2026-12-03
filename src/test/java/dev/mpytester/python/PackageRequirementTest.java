package dev.mpytester.python;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PackageRequirementTest {

    @Test
    void keepsRegularRequirementsAsTheyAre() {
        assertThat(PackageRequirement.toPipArguments("  mpremote   rshell==0.0.36 "))
                .containsExactly("mpremote", "rshell==0.0.36");
    }

    @ParameterizedTest
    @CsvSource({
        "https://github.com/espressif/esptool, https://github.com/espressif/esptool/archive/HEAD.zip",
        "https://github.com/espressif/esptool/, https://github.com/espressif/esptool/archive/HEAD.zip",
        "https://github.com/espressif/esptool.git, https://github.com/espressif/esptool/archive/HEAD.zip",
        "https://github.com/dhylands/rshell/tree/v0.0.36, https://github.com/dhylands/rshell/archive/v0.0.36.zip",
    })
    void rewritesGitHubRepositoryLinksToSourceArchives(String link, String expected) {
        assertThat(PackageRequirement.toPipArguments(link)).containsExactly(expected);
    }

    @Test
    void leavesOtherLinksUntouched() {
        String archive = "https://example.com/packages/tool-1.0.tar.gz";

        assertThat(PackageRequirement.toPipArguments(archive)).containsExactly(archive);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "-r requirements.txt", "requests --index-url http://example.com"})
    void rejectsEmptyInputAndPipOptions(String input) {
        assertThatThrownBy(() -> PackageRequirement.toPipArguments(input))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
