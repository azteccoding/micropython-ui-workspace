package dev.mpytester.ui.viewmodel;

import static org.assertj.core.api.Assertions.assertThat;

import dev.mpytester.process.ProcessResult;
import dev.mpytester.python.InstalledPackage;
import dev.mpytester.python.PipService;
import dev.mpytester.testsupport.FakeProcessRunner;
import dev.mpytester.testsupport.TestVenv;
import dev.mpytester.ui.AppThreads;
import dev.mpytester.ui.viewmodel.PackagesViewModel.Status;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PackagesViewModelTest {

    @TempDir
    Path directory;

    /** Set by a test to make "pip install" fail. */
    private boolean installFails;

    private final FakeProcessRunner runner = new FakeProcessRunner(command -> {
        if (command.contains("list")) {
            return new ProcessResult(0, "esptool==5.7.0\nmpremote==1.29.0\n");
        }
        return new ProcessResult(installFails && command.contains("--upgrade") ? 1 : 0, "");
    });

    private PackagesViewModel viewModel() {
        AppThreads threads = AppThreads.sameThread();
        PipService pip = new PipService(TestVenv.existing(directory, runner), runner);
        return new PackagesViewModel(pip, new ActivityLog(threads.ui()), threads);
    }

    @Test
    void refreshLoadsTheInstalledPackages() {
        PackagesViewModel viewModel = viewModel();

        viewModel.refresh();

        assertThat(viewModel.packages()).containsExactly(
                new InstalledPackage("esptool", "5.7.0"), new InstalledPackage("mpremote", "1.29.0"));
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.IDLE);
        assertThat(viewModel.busyProperty().get()).isFalse();
    }

    @Test
    void installRunsPipClearsTheFieldAndReloadsTheList() {
        PackagesViewModel viewModel = viewModel();
        viewModel.requirementProperty().set("rshell");

        viewModel.install();

        assertThat(runner.commandLines()).anyMatch(line -> line.endsWith("install --upgrade rshell"));
        assertThat(viewModel.requirementProperty().get()).isEmpty();
        assertThat(viewModel.packages()).hasSize(2);
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.DONE);
    }

    @Test
    void aFailedInstallKeepsTheTextSoItCanBeCorrected() {
        PackagesViewModel viewModel = viewModel();
        installFails = true;
        viewModel.requirementProperty().set("no-such-package");

        viewModel.install();

        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.FAILED);
        assertThat(viewModel.requirementProperty().get()).isEqualTo("no-such-package");
        assertThat(viewModel.busyProperty().get()).isFalse();
    }

    @Test
    void invalidInputIsReportedAsAFailure() {
        PackagesViewModel viewModel = viewModel();
        viewModel.requirementProperty().set("-r requirements.txt");

        viewModel.install();

        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.FAILED);
    }

    @Test
    void uninstallRemovesTheSelectedPackage() {
        PackagesViewModel viewModel = viewModel();
        viewModel.selectedPackageProperty().set(new InstalledPackage("rshell", "0.0.36"));

        viewModel.uninstallSelected();

        assertThat(runner.commandLines()).anyMatch(line -> line.endsWith("uninstall --yes rshell"));
        assertThat(viewModel.statusProperty().get()).isEqualTo(Status.DONE);
    }
}
