package dev.mpytester.ui.view;

import atlantafx.base.theme.Styles;
import dev.mpytester.python.InstalledPackage;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.ActivityLog;
import dev.mpytester.ui.viewmodel.PackagesViewModel;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/** "Python packages" tab: install libraries into the virtual environment and see what it contains. */
public final class PackagesView extends HBox {

    private final PackagesViewModel viewModel;

    public PackagesView(PackagesViewModel viewModel, ActivityLog log) {
        this.viewModel = viewModel;

        VBox installed = FormLayout.section("packages.section.installed", createTable(), createTableButtons());
        VBox.setVgrow(installed, Priority.ALWAYS);

        VBox form = FormLayout.formColumn(new VBox(16,
                FormLayout.section("packages.section.install", createInstallPane()),
                installed,
                createStatusPane()));

        getChildren().addAll(form, new ActivityLogPane(log));
        setSpacing(16);
        setPadding(new Insets(16));
    }

    private Node createInstallPane() {
        TextField requirement = new TextField();
        requirement.setPromptText(Messages.get("packages.requirement.prompt"));
        requirement.textProperty().bindBidirectional(viewModel.requirementProperty());
        requirement.setOnAction(event -> viewModel.install()); // Enter installs

        Button install = new Button(Messages.get("packages.install"), new FontIcon(Material2AL.GET_APP));
        install.getStyleClass().add(Styles.ACCENT);
        install.setMinWidth(Button.USE_PREF_SIZE);
        install.disableProperty().bind(viewModel.busyProperty().or(viewModel.requirementProperty().isEmpty()));
        install.setOnAction(event -> viewModel.install());

        Label hint = new Label(Messages.get("packages.requirement.hint"));
        hint.setWrapText(true);
        hint.setMinHeight(USE_PREF_SIZE); // show every line instead of truncating the text
        hint.getStyleClass().add(Styles.TEXT_MUTED);

        return new VBox(8, new HBox(8, FormLayout.grow(requirement), install), hint);
    }

    private TableView<InstalledPackage> createTable() {
        TableColumn<InstalledPackage, String> name = new TableColumn<>(Messages.get("packages.column.name"));
        name.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().name()));
        TableColumn<InstalledPackage, String> version = new TableColumn<>(Messages.get("packages.column.version"));
        version.setCellValueFactory(row -> new SimpleStringProperty(row.getValue().version()));

        TableView<InstalledPackage> table = new TableView<>(viewModel.packages());
        table.getColumns().add(name);
        table.getColumns().add(version);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label(Messages.get("packages.empty")));
        table.getStyleClass().add(Styles.DENSE);
        table.getSelectionModel().selectedItemProperty().addListener(
                (observable, previous, current) -> viewModel.selectedPackageProperty().set(current));
        VBox.setVgrow(table, Priority.ALWAYS);
        return table;
    }

    private Node createTableButtons() {
        Button refresh = new Button(Messages.get("packages.refresh"), new FontIcon(Material2MZ.REFRESH));
        refresh.disableProperty().bind(viewModel.busyProperty());
        refresh.setOnAction(event -> viewModel.refresh());

        Button uninstall = new Button(Messages.get("packages.uninstall"), new FontIcon(Material2AL.DELETE));
        uninstall.disableProperty().bind(
                viewModel.busyProperty().or(viewModel.selectedPackageProperty().isNull()));
        uninstall.setOnAction(event -> viewModel.uninstallSelected());

        return new HBox(8, refresh, uninstall);
    }

    private Node createStatusPane() {
        ProgressBar progress = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
        progress.setMaxWidth(Double.MAX_VALUE);
        progress.visibleProperty().bind(viewModel.busyProperty());
        return new VBox(8, progress, new StatusLabel("packages.status", viewModel.statusProperty()));
    }
}
