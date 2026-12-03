package dev.mpytester.ui.view;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.ActivityLog;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;

/**
 * Read-only console showing the shared {@link ActivityLog} (output of pip, esptool, mpremote...).
 * Each tool tab embeds its own instance; they all display the same log.
 */
public final class ActivityLogPane extends VBox {

    public ActivityLogPane(ActivityLog log) {
        Label title = new Label(Messages.get("log.title"));
        title.getStyleClass().add(Styles.TEXT_BOLD);

        Button clear = new Button(null, new FontIcon(Material2AL.DELETE_SWEEP));
        clear.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        clear.setOnAction(event -> log.clear());

        TextArea output = new TextArea(log.textProperty().get());
        output.setEditable(false);
        output.setWrapText(true);
        output.getStyleClass().add("activity-log");
        // Follow the output: move to the end every time a line is added.
        log.textProperty().addListener((observable, previous, current) -> {
            output.setText(current);
            output.positionCaret(current.length());
        });
        VBox.setVgrow(output, Priority.ALWAYS);

        HBox header = new HBox(title, new Spacer(), clear);
        header.setAlignment(Pos.CENTER_LEFT);

        getChildren().addAll(header, output);
        setSpacing(6);
        HBox.setHgrow(this, Priority.ALWAYS);
    }
}
