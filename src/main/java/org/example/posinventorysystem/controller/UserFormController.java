package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.model.Role;
import org.example.posinventorysystem.model.User;
import org.example.posinventorysystem.service.UserService;
import org.example.posinventorysystem.ui.Async;
import org.example.posinventorysystem.ui.Ui;

import java.util.List;

/** Add / Edit user dialog. A password is required for a new user; when editing, empty password fields keep the old one. */
public class UserFormController {
    @FXML private Label formTitleLabel, passwordHintLabel, formErrorLabel;
    @FXML private Button closeFormButton, cancelUserButton, saveUserButton;
    @FXML private TextField fullNameField, usernameField;
    @FXML private ComboBox<Role> roleCombo;
    @FXML private PasswordField passwordField, confirmPasswordField;
    @FXML private CheckBox activeCheckBox;

    private User editing;
    private boolean saved;

    @FXML
    private void initialize() {
        roleCombo.setConverter(Ui.converter(Role::getRoleName));
        closeFormButton.setOnAction(e -> Ui.closeWindow(saveUserButton));
        cancelUserButton.setOnAction(e -> Ui.closeWindow(saveUserButton));
        saveUserButton.setOnAction(e -> save());
        for (TextInputControl f : List.of(fullNameField, usernameField, passwordField, confirmPasswordField)) {
            f.textProperty().addListener((o, a, b) -> Ui.showMessage(formErrorLabel, null));
        }
        setUser(null);
    }

    /** null = add a new user. */
    public void setUser(User user) {
        this.editing = user;
        boolean add = user == null;
        formTitleLabel.setText(add ? "Add User" : "Edit User");
        Ui.show(passwordHintLabel, !add);
        passwordField.setPromptText(add ? "Enter password" : "Leave empty to keep");
        if (!add) {
            fullNameField.setText(user.getFullName());
            usernameField.setText(user.getUsername());
            activeCheckBox.setSelected(user.isActive());
        }
        Async.run(() -> AppContext.get().users.getRoles(), roles -> {
            roleCombo.setItems(javafx.collections.FXCollections.observableArrayList(roles));
            if (!add) {
                roles.stream().filter(r -> r.getRoleId().equals(user.getRoleId())).findFirst()
                        .ifPresent(r -> roleCombo.getSelectionModel().select(r));
            }
        });
    }

    public boolean isSaved() {
        return saved;
    }

    private void save() {
        String full = fullNameField.getText() == null ? "" : fullNameField.getText().trim();
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        Role role = roleCombo.getValue();
        String pass = passwordField.getText() == null ? "" : passwordField.getText();
        String confirm = confirmPasswordField.getText() == null ? "" : confirmPasswordField.getText();
        boolean add = editing == null;

        String problem = null;
        if (full.isEmpty()) problem = "Full name is required.";
        else if (username.isEmpty()) problem = "Username is required.";
        else if (role == null) problem = "Choose a role.";
        else if (add && pass.isEmpty()) problem = "Password is required for a new user.";
        else if (!pass.equals(confirm)) problem = "The two passwords do not match.";
        if (problem != null) {
            Ui.showMessage(formErrorLabel, problem);
            return;
        }

        User u = new User();
        u.setUserId(add ? null : editing.getUserId());
        u.setFullName(full);
        u.setUsername(username);
        u.setRoleId(role.getRoleId());
        boolean wantActive = activeCheckBox.isSelected();
        boolean wasActive = !add && editing.isActive();
        u.setActive(wasActive);

        saveUserButton.setDisable(true);
        Async.runVoid(() -> {
            UserService svc = AppContext.get().users;
            int id;
            if (add) {
                id = svc.add(u, pass);
                if (!wantActive) svc.setActive(id, false);
            } else {
                id = editing.getUserId();
                svc.update(u);
                if (!pass.isEmpty()) svc.resetPassword(id, pass);
                if (wantActive != wasActive) svc.setActive(id, wantActive);   // the service blocks disabling yourself
            }
        }, () -> {
            saved = true;
            Ui.closeWindow(saveUserButton);
        }, err -> {
            saveUserButton.setDisable(false);
            Ui.showMessage(formErrorLabel, Ui.message(err));
        });
    }
}
