package org.example.posinventorysystem.controller;

import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Text;
import javafx.util.Duration;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.repo.RepositoryException;
import org.example.posinventorysystem.service.BusinessException;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

import java.util.prefs.Preferences;

/** Login screen: checks the user with AuthService and opens the first page for his role. */
public class LoginController {
    private static final String PREF_USER = "rememberedUsername";

    @FXML private TextField usernameField, passwordVisibleField;
    @FXML private PasswordField passwordField;
    @FXML private Button toggleVisibilityButton, signInButton;
    @FXML private CheckBox rememberMeCheckBox;
    @FXML private HBox errorBanner, usernameBox, passwordBox, usernameErrorBox, passwordErrorBox;
    @FXML private Text bannerText;
    @FXML private Hyperlink retryLink;
    @FXML private Label usernameErrorLabel, passwordErrorLabel;
    @FXML private StackPane signInGraphic;
    @FXML private Pane spinner;
    @FXML private SVGPath checkIcon;

    private final Preferences prefs = Preferences.userNodeForPackage(LoginController.class);
    private RotateTransition spin;

    @FXML
    private void initialize() {
        // the visible text field and the password field always hold the same text
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        toggleVisibilityButton.setOnAction(e -> {
            boolean show = !passwordVisibleField.isVisible();
            Ui.show(passwordVisibleField, show);
            Ui.show(passwordField, !show);
            (show ? passwordVisibleField : passwordField).requestFocus();
        });
        signInButton.setOnAction(e -> signIn());
        passwordField.setOnAction(e -> signIn());
        passwordVisibleField.setOnAction(e -> signIn());
        usernameField.setOnAction(e -> passwordField.requestFocus());
        retryLink.setOnAction(e -> signIn());
        usernameField.textProperty().addListener((o, a, b) -> clearErrors());
        passwordField.textProperty().addListener((o, a, b) -> clearErrors());

        String saved = prefs.get(PREF_USER, "");
        if (!saved.isBlank()) {
            usernameField.setText(saved);
            rememberMeCheckBox.setSelected(true);
            javafx.application.Platform.runLater(passwordField::requestFocus);
        } else {
            javafx.application.Platform.runLater(usernameField::requestFocus);
        }
        clearErrors();
    }

    private void signIn() {
        if (signInButton.isDisabled()) return;
        clearErrors();
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();

        boolean ok = true;
        if (username.isEmpty()) { fieldError(usernameBox, usernameErrorBox, usernameErrorLabel, "Username is required"); ok = false; }
        if (password.isEmpty()) { fieldError(passwordBox, passwordErrorBox, passwordErrorLabel, "Password is required"); ok = false; }
        if (!ok) return;

        setBusy(true);
        Async.run(() -> {
            AppContext ctx = AppContext.get();
            ctx.auth.login(username, password);
            ctx.reloadSettings();
            return Boolean.TRUE;
        }, done -> {
            if (rememberMeCheckBox.isSelected()) prefs.put(PREF_USER, username); else prefs.remove(PREF_USER);
            showSuccess();
        }, this::showFailure);
    }

    private void showSuccess() {
        stopSpinner();
        Ui.show(signInGraphic, true);
        Ui.show(spinner, false);
        Ui.show(checkIcon, true);
        PauseTransition pause = new PauseTransition(Duration.millis(350));
        pause.setOnFinished(e -> Navigator.goHome());
        pause.play();
    }

    private void showFailure(Throwable t) {
        setBusy(false);
        boolean database = t instanceof RepositoryException || !(t instanceof BusinessException);
        bannerText.setText(database ? Ui.message(t) + " " : t.getMessage() + " ");
        errorBanner.getStyleClass().removeAll("banner-error", "banner-warning");
        errorBanner.getStyleClass().add(database ? "banner-warning" : "banner-error");
        Ui.show(retryLink, database);
        Ui.show(errorBanner, true);
        if (!database) {
            passwordField.requestFocus();
            passwordField.selectAll();
        }
    }

    private void setBusy(boolean busy) {
        signInButton.setDisable(busy);
        usernameField.setDisable(busy);
        passwordField.setDisable(busy);
        passwordVisibleField.setDisable(busy);
        toggleVisibilityButton.setDisable(busy);
        Ui.show(signInGraphic, busy);
        Ui.show(spinner, busy);
        Ui.show(checkIcon, false);
        if (busy) {
            spin = new RotateTransition(Duration.millis(800), spinner);
            spin.setByAngle(360);
            spin.setCycleCount(Animation.INDEFINITE);
            spin.setInterpolator(javafx.animation.Interpolator.LINEAR);
            spin.play();
        } else {
            stopSpinner();
        }
    }

    private void stopSpinner() {
        if (spin != null) spin.stop();
    }

    private void fieldError(HBox box, HBox errorBox, Label label, String text) {
        if (!box.getStyleClass().contains("error")) box.getStyleClass().add("error");
        label.setText(text);
        Ui.show(errorBox, true);
    }

    private void clearErrors() {
        usernameBox.getStyleClass().remove("error");
        passwordBox.getStyleClass().remove("error");
        Ui.show(usernameErrorBox, false);
        Ui.show(passwordErrorBox, false);
        Ui.show(errorBanner, false);
    }
}
