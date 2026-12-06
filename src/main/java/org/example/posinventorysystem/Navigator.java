package org.example.posinventorysystem.app;

import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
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
        } else {
            scene.setRoot(root);
        }
        current = view;
        stage.setTitle(isLogin ? "POS & Inventory Management System" : AppContext.get().storeName() + " - " + view.title());

        if (isLogin) {
            stage.setResizable(false);
            stage.setMaximized(false);
            stage.sizeToScene();
            stage.centerOnScreen();
        } else if (wasLogin) {
            stage.setResizable(true);
            Rectangle2D bounds = Screen.getPrimary().getVisualBounds();
            stage.setMinWidth(Math.min(1232, bounds.getWidth()));
            stage.setMinHeight(Math.min(600, bounds.getHeight()));
            stage.setWidth(Math.min(1366, bounds.getWidth()));
            stage.setHeight(Math.min(768, bounds.getHeight()));
            stage.centerOnScreen();
        }
        if (!stage.isShowing()) stage.show();
        return controller;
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
