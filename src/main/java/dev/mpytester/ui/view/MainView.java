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

    public MainView(DeviceBar deviceBar, ReplView replView, FirmwareView firmwareView,
                    PackagesView packagesView, BoardFilesView boardFilesView, EnvironmentBar environmentBar) {
        TabPane tabs = new TabPane(
                tab("tab.repl", new FontIcon(Material2AL.CODE), replView),
                tab("tab.firmware", new FontIcon(Material2AL.FLASH_ON), firmwareView),
                tab("tab.packages", new FontIcon(Material2AL.EXTENSION), packagesView),
                tab("tab.boardFiles", new FontIcon(Material2AL.FOLDER_OPEN), boardFilesView));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        setTop(deviceBar);
        setCenter(tabs);
        setBottom(environmentBar);
    }

    private static Tab tab(String titleKey, Node icon, Node content) {
        Tab tab = new Tab(Messages.get(titleKey), content);
        tab.setGraphic(icon);
        return tab;
    }
}
