package dev.mpytester.ui.view;

import dev.mpytester.ui.Messages;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;

/** Root layout: device bar on top, the tool tabs in the middle, status bar below. */
public final class MainView extends BorderPane {

    private final TabPane tabs;
    private final Tab boardFilesTab;
    /** The open editor tabs, by the path their file has on the board. */
    private final Map<String, Tab> editorTabs = new HashMap<>();

    public MainView(DeviceBar deviceBar, ReplView replView, FirmwareView firmwareView,
                    PackagesView packagesView, BoardFilesView boardFilesView, EnvironmentBar environmentBar) {
        boardFilesTab = tab("tab.boardFiles", new FontIcon(Material2AL.FOLDER_OPEN), boardFilesView);
        tabs = new TabPane(
                tab("tab.repl", new FontIcon(Material2AL.CODE), replView),
                tab("tab.firmware", new FontIcon(Material2AL.FLASH_ON), firmwareView),
                tab("tab.packages", new FontIcon(Material2AL.EXTENSION), packagesView),
                boardFilesTab);
        // The tool tabs are permanent; only the editor tabs added later can be closed.
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.ALL_TABS);
        tabs.getTabs().forEach(tab -> tab.setClosable(false));

        setTop(deviceBar);
        setCenter(tabs);
        setBottom(environmentBar);
    }

    /**
     * Brings the editor of a board file to the front.
     *
     * @return {@code false} when that file has no editor open
     */
    public boolean showEditor(String boardPath) {
        Tab tab = editorTabs.get(boardPath);
        if (tab == null) {
            return false;
        }
        tabs.getSelectionModel().select(tab);
        tab.getContent().requestFocus();
        return true;
    }

    /** Adds a tab for a new editor, next to the other tabs, and shows it. */
    public void addEditor(String boardPath, EditorView editor) {
        Tab tab = new Tab();
        tab.textProperty().bind(editor.titleBinding());
        tab.setGraphic(new FontIcon(Material2AL.EDIT));
        tab.setTooltip(new Tooltip(boardPath));
        tab.setContent(editor);
        // The close button goes through the editor, which may ask for confirmation first.
        tab.setOnCloseRequest(event -> {
            event.consume();
            editor.close();
        });
        editor.setOnBackToBoardFiles(() -> tabs.getSelectionModel().select(boardFilesTab));
        editor.setOnClosed(() -> {
            editorTabs.remove(boardPath);
            tabs.getSelectionModel().select(boardFilesTab);
            tabs.getTabs().remove(tab);
        });

        editorTabs.put(boardPath, tab);
        tabs.getTabs().add(tab);
        showEditor(boardPath);
    }

    private static Tab tab(String titleKey, Node icon, Node content) {
        Tab tab = new Tab(Messages.get(titleKey), content);
        tab.setGraphic(icon);
        return tab;
    }
}
