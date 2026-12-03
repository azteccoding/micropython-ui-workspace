package dev.mpytester.ui.view;

import atlantafx.base.controls.Spacer;
import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import dev.mpytester.serial.KnownUsbDevices;
import dev.mpytester.serial.SerialPortInfo;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.DeviceViewModel;
import dev.mpytester.ui.viewmodel.DeviceViewModel.ConnectionState;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/** Header of the window: detected devices, connection controls and the theme switch. */
public final class DeviceBar extends HBox {

    private final DeviceViewModel viewModel;

    public DeviceBar(DeviceViewModel viewModel, Node themeToggle) {
        this.viewModel = viewModel;

        Label title = new Label(Messages.get("app.title"), new FontIcon(Material2MZ.MEMORY));
        title.getStyleClass().add(Styles.TITLE_4);
        title.setMinWidth(USE_PREF_SIZE); // never truncate the title when the window is narrow

        getChildren().addAll(title, new Spacer(), createPortSelector(), createConnectButton(),
                createAutoConnectSwitch(), createStateBadge(), themeToggle);
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(12);
        setPadding(new Insets(12, 16, 12, 16));
        getStyleClass().add("device-bar");
    }

    private ComboBox<SerialPortInfo> createPortSelector() {
        ComboBox<SerialPortInfo> selector = new ComboBox<>(viewModel.ports());
        selector.setPrefWidth(300);
        selector.setPlaceholder(new Label(Messages.get("device.none")));
        selector.setPromptText(Messages.get("device.none"));
        selector.setCellFactory(list -> new PortCell());
        selector.setButtonCell(new PortCell());
        selector.valueProperty().bindBidirectional(viewModel.selectedPortProperty());
        // The port cannot be changed while it is open.
        selector.disableProperty().bind(viewModel.stateProperty().isNotEqualTo(ConnectionState.DISCONNECTED));
        return selector;
    }

    private Button createConnectButton() {
        Button button = new Button();
        button.setMinWidth(130);
        button.textProperty().bind(Bindings.createStringBinding(
                () -> Messages.get(viewModel.stateProperty().get() == ConnectionState.DISCONNECTED
                        ? "device.connect" : "device.disconnect"),
                viewModel.stateProperty()));
        button.graphicProperty().bind(Bindings.createObjectBinding(
                () -> new FontIcon(viewModel.stateProperty().get() == ConnectionState.DISCONNECTED
                        ? Material2AL.LINK : Material2AL.LINK_OFF),
                viewModel.stateProperty()));
        button.disableProperty().bind(viewModel.selectedPortProperty().isNull()
                .or(viewModel.stateProperty().isEqualTo(ConnectionState.CONNECTING)));
        button.setOnAction(event -> {
            if (viewModel.stateProperty().get() == ConnectionState.DISCONNECTED) {
                viewModel.connect();
            } else {
                viewModel.disconnect();
            }
        });
        return button;
    }

    private ToggleSwitch createAutoConnectSwitch() {
        ToggleSwitch toggle = new ToggleSwitch(Messages.get("device.autoConnect"));
        toggle.selectedProperty().bindBidirectional(viewModel.autoConnectProperty());
        toggle.setMinWidth(USE_PREF_SIZE);
        return toggle;
    }

    /** Coloured pill that shows the connection state, or that the last connection attempt failed. */
    private Label createStateBadge() {
        Label badge = new Label();
        badge.getStyleClass().add("state-badge");
        badge.setMinWidth(USE_PREF_SIZE);
        Runnable refresh = () -> {
            ConnectionState state = viewModel.stateProperty().get();
            String error = viewModel.errorMessageProperty().get();
            boolean failed = state == ConnectionState.DISCONNECTED && !error.isEmpty();

            // The badge stays short; the full error text is available as a tooltip.
            badge.setText(Messages.get(failed ? "device.state.error" : "device.state." + state.name().toLowerCase()));
            badge.setTooltip(failed ? new Tooltip(error) : null);
            badge.getStyleClass().removeAll(Styles.SUCCESS, Styles.DANGER, Styles.WARNING);
            if (failed) {
                badge.getStyleClass().add(Styles.DANGER);
            } else if (state == ConnectionState.CONNECTED) {
                badge.getStyleClass().add(Styles.SUCCESS);
            } else if (state == ConnectionState.CONNECTING) {
                badge.getStyleClass().add(Styles.WARNING);
            }
        };
        viewModel.stateProperty().addListener(observable -> refresh.run());
        viewModel.errorMessageProperty().addListener(observable -> refresh.run());
        refresh.run();
        return badge;
    }

    /** Shows a port as "COM3 - WCH CH340 (1A86:7523)". */
    private static final class PortCell extends ListCell<SerialPortInfo> {

        @Override
        protected void updateItem(SerialPortInfo port, boolean empty) {
            super.updateItem(port, empty);
            if (empty || port == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            String chip = KnownUsbDevices.describe(port).orElse(port.description());
            setText(port.systemName() + " - " + chip + " (" + port.usbId() + ")");
            setGraphic(new FontIcon(Material2MZ.USB));
        }
    }
}
