package dev.mpytester.ui.viewmodel;

import dev.mpytester.python.PythonEnvironmentException;
import dev.mpytester.python.PythonNotFoundException;
import dev.mpytester.python.VenvManager;
import dev.mpytester.ui.AppThreads;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Tracks the automatic setup of the Python virtual environment. */
public final class EnvironmentViewModel {

    public enum State {
        /** The environment is being verified or created. */
        PREPARING,
        /** The environment exists and contains esptool. */
        READY,
        /** Python is not installed, so the environment cannot be created. */
        PYTHON_MISSING,
        /** Python is installed but the setup failed (see {@link #detailProperty()}). */
        FAILED
    }

    private static final Logger LOG = LoggerFactory.getLogger(EnvironmentViewModel.class);

    private final VenvManager venvManager;
    private final ActivityLog log;
    private final AppThreads threads;
    private final ReadOnlyObjectWrapper<State> state = new ReadOnlyObjectWrapper<>(State.PREPARING);
    private final ReadOnlyStringWrapper detail = new ReadOnlyStringWrapper("");

    public EnvironmentViewModel(VenvManager venvManager, ActivityLog log, AppThreads threads) {
        this.venvManager = venvManager;
        this.log = log;
        this.threads = threads;
    }

    public ReadOnlyObjectProperty<State> stateProperty() {
        return state.getReadOnlyProperty();
    }

    /** Extra information about the current state: the venv location or the failure cause. */
    public ReadOnlyStringProperty detailProperty() {
        return detail.getReadOnlyProperty();
    }

    /** Creates or verifies the environment in the background. Safe to call again to retry. */
    public void prepare() {
        state.set(State.PREPARING);
        detail.set("");
        threads.background().execute(() -> {
            try {
                String location = venvManager.ensureReady(log::append).directory().toString();
                publish(State.READY, location);
            } catch (PythonNotFoundException e) {
                publish(State.PYTHON_MISSING, e.getMessage());
            } catch (PythonEnvironmentException e) {
                LOG.warn("Python environment setup failed", e);
                log.append(e.getMessage());
                publish(State.FAILED, e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                publish(State.FAILED, "Interrupted");
            }
        });
    }

    private void publish(State newState, String newDetail) {
        threads.ui().execute(() -> {
            state.set(newState);
            detail.set(newDetail);
        });
    }
}
