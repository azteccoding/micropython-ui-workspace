package dev.mpytester.ui.view;

import atlantafx.base.theme.Styles;
import dev.mpytester.ui.Messages;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.Label;

/**
 * Label that shows the translated text of a view model status enum.
 *
 * <p>The message key is {@code <prefix>.<enum constant in lower case>}; the constants named
 * {@code DONE} and {@code FAILED} are painted with the success and danger colours.
 */
final class StatusLabel extends Label {

    <E extends Enum<E>> StatusLabel(String keyPrefix, ObservableValue<E> status) {
        setWrapText(true);
        setMinHeight(USE_PREF_SIZE); // show every line instead of truncating the text
        status.addListener((observable, previous, current) -> show(keyPrefix, current));
        show(keyPrefix, status.getValue());
    }

    private void show(String keyPrefix, Enum<?> status) {
        setText(Messages.get(keyPrefix + "." + status.name().toLowerCase()));
        getStyleClass().removeAll(Styles.SUCCESS, Styles.DANGER);
        if (status.name().equals("DONE")) {
            getStyleClass().add(Styles.SUCCESS);
        } else if (status.name().equals("FAILED")) {
            getStyleClass().add(Styles.DANGER);
        }
    }
}
