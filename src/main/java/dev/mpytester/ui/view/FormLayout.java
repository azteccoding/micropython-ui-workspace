package dev.mpytester.ui.view;

import atlantafx.base.theme.Styles;
import dev.mpytester.ui.Messages;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Small layout helpers shared by the tool tabs so that their forms look the same. */
final class FormLayout {

    /** Width of the form column on the left of each tool tab. */
    static final double FORM_WIDTH = 440;

    private static final double LABEL_COLUMN_WIDTH = 110;

    private FormLayout() {
    }

    /** A titled, card-like group of controls. */
    static VBox section(String titleKey, Node... content) {
        Label title = new Label(Messages.get(titleKey));
        title.getStyleClass().add(Styles.TEXT_BOLD);
        VBox box = new VBox(10, title);
        box.getChildren().addAll(content);
        box.getStyleClass().add("form-section");
        return box;
    }

    static GridPane grid() {
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        return grid;
    }

    /** Adds a "label: field" row to a grid created by {@link #grid()}. */
    static void addRow(GridPane grid, int row, String labelKey, Node field) {
        Label label = new Label(Messages.get(labelKey));
        label.setMinWidth(LABEL_COLUMN_WIDTH);
        grid.add(label, 0, row);
        grid.add(field, 1, row);
        GridPane.setHgrow(field, Priority.ALWAYS);
        if (field instanceof ComboBox<?> comboBox) {
            comboBox.setMaxWidth(Double.MAX_VALUE);
        }
    }

    /** Lets a node take the remaining width of its {@link HBox}. */
    static <T extends Node> T grow(T node) {
        HBox.setHgrow(node, Priority.ALWAYS);
        if (node instanceof ComboBox<?> comboBox) {
            comboBox.setMaxWidth(Double.MAX_VALUE);
        }
        return node;
    }

    /** Fixes the width of the form column. */
    static <T extends VBox> T formColumn(T column) {
        column.setMinWidth(FORM_WIDTH);
        column.setMaxWidth(FORM_WIDTH);
        return column;
    }
}
