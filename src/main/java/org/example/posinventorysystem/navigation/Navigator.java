package org.example.posinventorysystem.navigation;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.service.CurrentUser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;

/**
 * Loads FXML screens into the main window and opens the modal form dialogs.
 * The controller of each FXML is declared inside the FXML (fx:controller), so this class only has to
 * load the file, hand the controller to the caller (to pass parameters) and show it.
 */
public final class Navigator {
    private static Stage stage;
    private static Scene scene;
    private static View current;

    private Navigator() { }

    public static void init(Stage primaryStage) {
        stage = primaryStage;
        try (java.io.InputStream in = Navigator.class.getResourceAsStream("/org/example/posinventorysystem/images/stockline-icon.png")) {
            if (in != null) stage.getIcons().add(new javafx.scene.image.Image(in));
        } catch (java.io.IOException ignored) { }
    }

    public static Stage stage() {
        return stage;
    }

    public static View current() {
        return current;
    }

    /** First screen after start-up. */
    public static void start() {
        show(View.LOGIN);
    }

    /** Where a user lands after signing in. */
    public static View homeFor(boolean admin) {
        return admin ? View.DASHBOARD : View.NEW_SALE;
    }

    public static void goHome() {
        show(homeFor(CurrentUser.isAdmin()));
    }

    public static <C> C show(View view) {
        return show(view, null);
    }

    /**
     * Shows a screen. {@code init} runs right after the FXML is loaded and before the screen is displayed:
     * use it to pass a parameter (e.g. the sale id) to the screen's controller.
     */
    public static <C> C show(View view, Consumer<C> init) {
        FXMLLoader loader = new FXMLLoader(Navigator.class.getResource(view.path()));
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not open " + view.path(), e);
        }
        C controller = loader.getController();
        if (init != null) init.accept(controller);

        boolean wasLogin = current == View.LOGIN || current == null;
        boolean isLogin = view == View.LOGIN;

        if (scene == null) {
            scene = new Scene(root);
            installShortcuts(scene);
            stage.setScene(scene);
        }
        current = view;
        stage.setTitle(isLogin ? "Stockline" : "Stockline - " + view.title());

        if (isLogin) {
            scene.setRoot(root);
            stage.setResizable(false);
            stage.setMaximized(false);
            stage.sizeToScene();
            stage.centerOnScreen();
        } else if (wasLogin) {
            stage.setResizable(true);
            Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
            double targetWidth = Math.min(1366, bounds.getWidth());
            double targetHeight = Math.min(768, bounds.getHeight());
            stage.setMinWidth(Math.min(1232, bounds.getWidth()));
            stage.setMinHeight(Math.min(600, bounds.getHeight()));
            showWithBufferedResize(root, targetWidth, targetHeight);
        } else {
            scene.setRoot(root);
        }
        if (!stage.isShowing()) stage.show();
        return controller;
    }

    /**
     * Keeps a pre-rendered image of the destination page on screen while the native window
     * changes from the compact login size to the full application size. The real page is
     * then faded in over the buffer, avoiding the visible intermediate layout jump.
     */
    private static void showWithBufferedResize(Parent destination, double targetWidth, double targetHeight) {
        ImageView buffer = null;
        Scene preview = null;
        try {
            // Render the destination at its final dimensions before exposing it in the window.
            preview = new Scene(destination, targetWidth, targetHeight);
            destination.applyCss();
            destination.resize(targetWidth, targetHeight);
            destination.layout();
            WritableImage image = destination.snapshot(new SnapshotParameters(), null);
            buffer = new ImageView(image);
            buffer.setFitWidth(targetWidth);
            buffer.setFitHeight(targetHeight);
            buffer.setPreserveRatio(false);
            buffer.setSmooth(true);
        } catch (RuntimeException ignored) {
            // Snapshotting can fail on some graphics pipelines; the normal resize remains safe.
        } finally {
            if (preview != null) preview.setRoot(new Pane()); // detach destination from the preview scene
        }

        if (buffer == null) {
            scene.setRoot(destination);
            stage.setWidth(targetWidth);
            stage.setHeight(targetHeight);
            stage.centerOnScreen();
            return;
        }

        // ImageView is a Node, not a Parent; place it inside a Parent before using it as a Scene root.
        StackPane bufferRoot = new StackPane(buffer);
        bufferRoot.setPrefSize(targetWidth, targetHeight);
        bufferRoot.setMinSize(targetWidth, targetHeight);
        bufferRoot.setMaxSize(targetWidth, targetHeight);
        scene.setRoot(bufferRoot);
        stage.setWidth(targetWidth);
        stage.setHeight(targetHeight);
        stage.centerOnScreen();

        Platform.runLater(() -> {
            scene.setRoot(destination);
            destination.setOpacity(0);
            FadeTransition fade = new FadeTransition(Duration.millis(140), destination);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.play();
        });
    }

    /** Opens a modal dialog and blocks until it is closed. Returns its controller so the caller can read the result. */
    public static <C> C openDialog(View view, Window owner, Consumer<C> init) {
        FXMLLoader loader = new FXMLLoader(Navigator.class.getResource(view.path()));
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not open " + view.path(), e);
        }
        C controller = loader.getController();
        if (init != null) init.accept(controller);

        Stage dialog = new Stage(StageStyle.TRANSPARENT);
        dialog.initOwner(owner != null ? owner : stage);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(view.title());

        // The dialog FXML draws its own rounded card, so the window itself is transparent.
        Scene dialogScene = new Scene(root);
        dialogScene.setFill(Color.TRANSPARENT);
        dialogScene.getAccelerators().put(new KeyCodeCombination(KeyCode.ESCAPE), dialog::close);
        makeDraggable(root, dialog);
        dialog.setScene(dialogScene);
        dialog.setOnShown(e -> centerOnOwner(dialog));
        dialog.showAndWait();
        return controller;
    }

    private static void centerOnOwner(Stage dialog) {
        Window owner = dialog.getOwner();
        if (owner == null) return;
        dialog.setX(owner.getX() + (owner.getWidth() - dialog.getWidth()) / 2);
        dialog.setY(owner.getY() + (owner.getHeight() - dialog.getHeight()) / 2);
    }

    private static void makeDraggable(Parent root, Stage dialog) {
        Node head = root.lookup(".dialog-head");
        if (head == null) return;
        double[] offset = new double[2];
        head.setOnMousePressed(e -> { offset[0] = e.getSceneX(); offset[1] = e.getSceneY(); });
        head.setOnMouseDragged(e -> { dialog.setX(e.getScreenX() - offset[0]); dialog.setY(e.getScreenY() - offset[1]); });
    }

    /** Ctrl+K focuses the global search box in the top bar (when the current screen has one). */
    private static void installShortcuts(Scene s) {
        s.getAccelerators().put(new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN), () -> {
            Node n = s.getRoot().lookup("#globalSearchField");
            if (n instanceof TextField tf) {
                tf.requestFocus();
                tf.selectAll();
            }
        });
    }
}
