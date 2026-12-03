package dev.mpytester;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Styles;
import dev.mpytester.ui.Messages;
import dev.mpytester.ui.view.BoardFilesView;
import dev.mpytester.ui.view.DeviceBar;
import dev.mpytester.ui.view.EditorView;
import dev.mpytester.ui.view.EnvironmentBar;
import dev.mpytester.ui.view.FirmwareView;
import dev.mpytester.ui.view.MainView;
import dev.mpytester.ui.view.PackagesView;
import dev.mpytester.ui.view.ReplView;
import dev.mpytester.ui.viewmodel.EditorViewModel;
import java.util.Objects;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.stage.Stage;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** JavaFX application: builds the window around the {@link AppContext} and manages its life cycle. */
public final class MicroPythonTesterApp extends Application {

    private static final Logger LOG = LoggerFactory.getLogger(MicroPythonTesterApp.class);
    private static final String STYLESHEET = "/dev/mpytester/app.css";

    private AppContext context;
    private boolean darkTheme = true;

    @Override
    public void start(Stage stage) {
        applyTheme();
        context = new AppContext();
        if (!context.platform().isCurrentOperatingSystem()) {
            LOG.warn("This build targets {}; Python detection will not work on this system",
                    context.platform().displayName());
        }

        MainView root = new MainView(
                new DeviceBar(context.deviceViewModel(), createThemeToggle()),
                new ReplView(context.replViewModel(), context.deviceViewModel()),
                new FirmwareView(context.firmwareViewModel(), context.activityLog()),
                new PackagesView(context.packagesViewModel(), context.activityLog()),
                new BoardFilesView(context.boardFilesViewModel(), context.activityLog()),
                new EnvironmentBar(context.environmentViewModel(), url -> getHostServices().showDocument(url)));

        // Editing a board file opens it in an editor tab of its own, or shows the one it already has.
        context.boardFilesViewModel().setEditHandlers(
                file -> root.showEditor(file.path()),
                (file, localCopy) -> {
                    EditorViewModel editor = context.newEditorViewModel();
                    editor.openBoardFile(file, localCopy);
                    root.addEditor(file.path(), new EditorView(editor));
                });

        Scene scene = new Scene(root, 1100, 700);
        scene.getStylesheets().add(
                Objects.requireNonNull(getClass().getResource(STYLESHEET), STYLESHEET).toExternalForm());

        stage.setTitle(Messages.get("app.title"));
        stage.setMinWidth(900);
        stage.setMinHeight(560);
        stage.setScene(scene);
        stage.show();

        context.start();
    }

    @Override
    public void stop() {
        if (context != null) {
            context.close();
        }
    }

    private Button createThemeToggle() {
        Button toggle = new Button(null, new FontIcon(Material2AL.BRIGHTNESS_4));
        toggle.getStyleClass().addAll(Styles.BUTTON_ICON, Styles.FLAT);
        toggle.setTooltip(new Tooltip(Messages.get("app.toggleTheme")));
        toggle.setOnAction(event -> {
            darkTheme = !darkTheme;
            applyTheme();
        });
        return toggle;
    }

    /** AtlantaFX themes are complete user-agent stylesheets, so switching is a single call. */
    private void applyTheme() {
        Application.setUserAgentStylesheet(
                (darkTheme ? new PrimerDark() : new PrimerLight()).getUserAgentStylesheet());
    }
}
