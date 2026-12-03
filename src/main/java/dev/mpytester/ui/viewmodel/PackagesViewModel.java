package dev.mpytester.ui.viewmodel;

import dev.mpytester.python.InstalledPackage;
import dev.mpytester.python.PipService;
import dev.mpytester.python.PythonEnvironmentException;
import dev.mpytester.ui.AppThreads;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** State and behaviour of the "Python packages" screen: the content of the virtual environment. */
public final class PackagesViewModel {

    /** What the screen is doing; the view translates it into a status message. */
    public enum Status { IDLE, LOADING, INSTALLING, UNINSTALLING, DONE, FAILED }

    /** A step that talks to pip and may fail. */
    @FunctionalInterface
    private interface PipAction {
        void run() throws PythonEnvironmentException, InterruptedException;
    }

    private static final Logger LOG = LoggerFactory.getLogger(PackagesViewModel.class);

    private final PipService pipService;
    private final ActivityLog log;
    private final AppThreads threads;

    private final ObservableList<InstalledPackage> packages = FXCollections.observableArrayList();
    private final ObjectProperty<InstalledPackage> selectedPackage = new SimpleObjectProperty<>();
    private final StringProperty requirement = new SimpleStringProperty("");
    private final ReadOnlyBooleanWrapper busy = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>(Status.IDLE);

    public PackagesViewModel(PipService pipService, ActivityLog log, AppThreads threads) {
        this.pipService = pipService;
        this.log = log;
        this.threads = threads;
    }

    public ObservableList<InstalledPackage> packages() {
        return packages;
    }

    public ObjectProperty<InstalledPackage> selectedPackageProperty() {
        return selectedPackage;
    }

    /** Text of the install field: package names, version specifiers or a GitHub link. */
    public StringProperty requirementProperty() {
        return requirement;
    }

    public ReadOnlyBooleanProperty busyProperty() {
        return busy.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    /** Reloads the list of installed packages. */
    public void refresh() {
        execute(Status.LOADING, Status.IDLE, () -> { });
    }

    /** Installs what is written in {@link #requirementProperty()} and clears the field on success. */
    public void install() {
        String wanted = requirement.get();
        if (wanted == null || wanted.isBlank()) {
            return;
        }
        execute(Status.INSTALLING, Status.DONE, () -> {
            pipService.install(wanted, log::append);
            threads.ui().execute(() -> requirement.set(""));
        });
    }

    public void uninstallSelected() {
        InstalledPackage selected = selectedPackage.get();
        if (selected != null) {
            execute(Status.UNINSTALLING, Status.DONE, () -> pipService.uninstall(selected.name(), log::append));
        }
    }

    /** Runs a pip action in the background and then reloads the package list. */
    private void execute(Status running, Status onSuccess, PipAction action) {
        if (busy.get()) {
            return;
        }
        busy.set(true);
        status.set(running);
        threads.background().execute(() -> {
            try {
                action.run();
                List<InstalledPackage> installed = pipService.listPackages();
                threads.ui().execute(() -> {
                    packages.setAll(installed);
                    finish(onSuccess);
                });
            } catch (PythonEnvironmentException | IllegalArgumentException e) {
                LOG.warn("pip operation failed", e);
                log.append("ERROR: " + e.getMessage());
                threads.ui().execute(() -> finish(Status.FAILED));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                threads.ui().execute(() -> finish(Status.FAILED));
            }
        });
    }

    private void finish(Status result) {
        busy.set(false);
        status.set(result);
    }
}
