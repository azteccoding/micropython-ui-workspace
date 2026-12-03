package dev.mpytester.ui.view;

import dev.mpytester.ui.Messages;
import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;

/** Root layout: device bar on top, the tool tabs in the middle, status bar below. */
public final class MainView extends BorderPane {

    private final TabPane tabs;
    private final Tab boardFilesTab;
    private final Tab editorTab;

    public MainView(DeviceBar deviceBar, ReplView replView, FirmwareView firmwareView,
                    PackagesView packagesView, BoardFilesView boardFilesView, EditorView editorView,
                    EnvironmentBar environmentBar) {
        boardFilesTab = tab("tab.boardFiles", new FontIcon(Material2AL.FOLDER_OPEN), boardFilesView);
        editorTab = tab("tab.editor", new FontIcon(Material2AL.EDIT), editorView);
        tabs = new TabPane(
                tab("tab.repl", new FontIcon(Material2AL.CODE), replView),
                tab("tab.firmware", new FontIcon(Material2AL.FLASH_ON), firmwareView),
                tab("tab.packages", new FontIcon(Material2AL.EXTENSION), packagesView),
                boardFilesTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        setTop(deviceBar);
        setCenter(tabs);
        setBottom(environmentBar);
    }

    /** Shows the editor tab, which only exists once a file has been opened for editing. */
    public void showEditor() {
        if (!tabs.getTabs().contains(editorTab)) {
            tabs.getTabs().add(editorTab);
        }
        tabs.getSelectionModel().select(editorTab);
        editorTab.getContent().requestFocus();
    }

    public void showBoardFiles() {
        tabs.getSelectionModel().select(boardFilesTab);
    }

    private static Tab tab(String titleKey, Node icon, Node content) {
        Tab tab = new Tab(Messages.get(titleKey), content);
        tab.setGraphic(icon);
        return tab;
    }
}
