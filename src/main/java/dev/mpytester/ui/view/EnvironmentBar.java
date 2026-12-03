package dev.mpytester.ui.view;

import atlantafx.base.controls.Spacer;
import atlantafx.base.theme.Styles;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.viewmodel.EnvironmentViewModel;
import dev.mpytester.ui.viewmodel.EnvironmentViewModel.State;
import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.HBox;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;

/** Status bar at the bottom of the window showing the state of the Python environment. */
public final class EnvironmentBar extends HBox {

    private static final String PYTHON_DOWNLOAD_URL = "https://www.python.org/downloads/";

    private final EnvironmentViewModel viewModel;
    private final Label status = new Label();
    private final ProgressIndicator spinner = new ProgressIndicator();
    private final Hyperlink downloadPython = new Hyperlink(Messages.get("environment.downloadPython"));
    private final Button retry = new Button(Messages.get("environment.retry"), new FontIcon(Material2MZ.REFRESH));

    /**
     * @param urlOpener opens a web address in the system browser
     */
    public EnvironmentBar(EnvironmentViewModel viewModel, Consumer<String> urlOpener) {
        this.viewModel = viewModel;

        spinner.setMaxSize(16, 16);
        retry.getStyleClass().addAll(Styles.SMALL, Styles.FLAT);
        retry.setOnAction(event -> viewModel.prepare());
        retry.setMinWidth(USE_PREF_SIZE);
        downloadPython.setMinWidth(USE_PREF_SIZE);
        downloadPython.setOnAction(event -> urlOpener.accept(PYTHON_DOWNLOAD_URL));

        getChildren().addAll(spinner, status, new Spacer(), downloadPython, retry);
        setAlignment(Pos.CENTER_LEFT);
        setSpacing(8);
        setPadding(new Insets(6, 16, 6, 16));
        getStyleClass().add("environment-bar");

        viewModel.stateProperty().addListener(observable -> refresh());
        viewModel.detailProperty().addListener(observable -> refresh());
        refresh();
    }

    private void refresh() {
        State state = viewModel.stateProperty().get();
        status.setText(Messages.get("environment.state." + state.name().toLowerCase(),
                viewModel.detailProperty().get()));
        status.setGraphic(switch (state) {
            case READY -> new FontIcon(Material2AL.CHECK_CIRCLE);
            case PYTHON_MISSING, FAILED -> new FontIcon(Material2MZ.WARNING);
            case PREPARING -> null;
        });
        status.getStyleClass().removeAll(Styles.SUCCESS, Styles.WARNING);
        if (state == State.READY) {
            status.getStyleClass().add(Styles.SUCCESS);
        } else if (state != State.PREPARING) {
            status.getStyleClass().add(Styles.WARNING);
        }

        setShown(spinner, state == State.PREPARING);
        setShown(downloadPython, state == State.PYTHON_MISSING);
        setShown(retry, state == State.PYTHON_MISSING || state == State.FAILED);
    }

    private static void setShown(javafx.scene.Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}
