package dev.mpytester.ui.viewmodel;

import java.util.concurrent.Executor;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;

/**
 * Text log shared by the long-running operations (environment setup, downloads, flashing).
 * {@link #append(String)} may be called from any thread.
 */
public final class ActivityLog {

    /** Upper bound of retained characters; the oldest text is dropped beyond it. */
    private static final int MAX_CHARACTERS = 200_000;

    private final Executor ui;
    private final ReadOnlyStringWrapper text = new ReadOnlyStringWrapper("");

    public ActivityLog(Executor ui) {
        this.ui = ui;
    }

    public ReadOnlyStringProperty textProperty() {
        return text.getReadOnlyProperty();
    }

    public void append(String line) {
        ui.execute(() -> {
            String updated = text.get() + line + "\n";
            if (updated.length() > MAX_CHARACTERS) {
                updated = updated.substring(updated.length() - MAX_CHARACTERS);
            }
            text.set(updated);
        });
    }

    public void clear() {
        ui.execute(() -> text.set(""));
    }
}
