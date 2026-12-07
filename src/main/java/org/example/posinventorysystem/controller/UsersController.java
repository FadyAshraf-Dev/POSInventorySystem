package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Role;
import org.example.posinventorysystem.model.User;
import org.example.posinventorysystem.service.CurrentUser;
import org.example.posinventorysystem.navigation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Users page (admin): add / edit users, activate / deactivate, reset a password, delete. */
public class UsersController extends PageController {
    @FXML private Label usersSubtitleLabel, userCountLabel, pageInfoLabel;
    @FXML private Button addUserButton, prevPageButton, nextPageButton;
    @FXML private TextField userSearchField;
    @FXML private ComboBox<String> roleFilterCombo, userStatusFilterCombo;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> userIdCol, fullNameCol, usernameCol, roleCol;
    @FXML private TableColumn<User, User> userStatusCol, actionsCol;

    private Pager<User> pager;
    private List<User> all = List.of();
    private Map<Integer, String> roleNames = Map.of();

    @FXML
    private void initialize() {
        setupChrome(View.USERS);
        pager = new Pager<>(usersTable, pageInfoLabel, prevPageButton, nextPageButton, "user");

        Ui.textColumn(userIdCol, u -> String.valueOf(u.getUserId()));
        Ui.textColumn(fullNameCol, User::getFullName);
        Ui.textColumn(usernameCol, User::getUsername);
        Ui.textColumn(roleCol, u -> roleNames.getOrDefault(u.getRoleId(), "-"));
        Ui.badgeColumn(userStatusCol, u -> u.isActive() ? "Active" : "Inactive", u -> u.isActive() ? "badge-green" : "badge-amber");
        Ui.actionsColumn(actionsCol, u -> List.of(
                Ui.editButton(() -> openForm(u)),
                Ui.iconButton(Ui.ICON_KEY, "icon-gray", "Reset password", () -> resetPassword(u)),
                Ui.iconButton(Ui.ICON_POWER, u.isActive() ? "icon-red" : "icon-gray",
                        u.isActive() ? "Deactivate" : "Activate", () -> toggleActive(u)),
                Ui.deleteButton(() -> delete(u))));

        Ui.fillFilter(userStatusFilterCombo, "All statuses", List.of("Active", "Inactive"));
        userStatusFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        roleFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        userSearchField.textProperty().addListener((o, a, b) -> applyFilter());
        addUserButton.setOnAction(e -> openForm(null));
        reload();
    }

    private void reload() {
        record Data(List<User> users, List<Role> roles) { }
        Async.run(() -> new Data(AppContext.get().users.getAll(), AppContext.get().users.getRoles()), d -> {
            all = d.users();
            roleNames = d.roles().stream().collect(Collectors.toMap(Role::getRoleId, Role::getRoleName));
            String selected = roleFilterCombo.getValue();
            Ui.fillFilter(roleFilterCombo, "All roles", d.roles().stream().map(Role::getRoleName).toList());
            if (selected != null && roleFilterCombo.getItems().contains(selected)) roleFilterCombo.setValue(selected);
            usersSubtitleLabel.setText("Manage who can sign in and what they can do");
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = userSearchField.getText() == null ? "" : userSearchField.getText().trim().toLowerCase();
        String role = roleFilterCombo.getValue();
        String status = userStatusFilterCombo.getValue();
        List<User> shown = all.stream()
                .filter(u -> t.isEmpty() || u.getFullName().toLowerCase().contains(t) || u.getUsername().toLowerCase().contains(t))
                .filter(u -> role == null || role.startsWith("All ") || role.equals(roleNames.get(u.getRoleId())))
                .filter(u -> status == null || status.startsWith("All ") || ("Active".equals(status) == u.isActive()))
                .toList();
        pager.setItems(shown);
        userCountLabel.setText(Ui.plural(shown.size(), "user"));
    }

    private void openForm(User user) {
        UserFormController form = Navigator.openDialog(View.USER_FORM, Navigator.stage(),
                (UserFormController c) -> c.setUser(user));
        if (form.isSaved()) reload();
    }

    private void toggleActive(User u) {
        boolean target = !u.isActive();
        if (!Ui.confirm(target ? "Activate user" : "Deactivate user",
                (target ? "Activate " : "Deactivate ") + u.getFullName() + "?")) return;
        Async.runVoid(() -> AppContext.get().users.setActive(u.getUserId(), target), this::reload);
    }

    private void resetPassword(User u) {
        Ui.prompt("Reset password", "New password for " + u.getFullName(), "New password:").ifPresent(pw ->
                Async.runVoid(() -> AppContext.get().users.resetPassword(u.getUserId(), pw),
                        () -> Ui.info("Reset password", "The password of " + u.getFullName() + " was changed.")));
    }

    private void delete(User u) {
        if (CurrentUser.getUser() != null && CurrentUser.getUser().getUserId().equals(u.getUserId())) {
            Ui.error("You cannot delete your own account.");
            return;
        }
        if (!Ui.confirm("Delete user", "Delete the user \"" + u.getUsername() + "\"?")) return;
        Async.runVoid(() -> AppContext.get().users.deleteUser(u.getUserId()), this::reload);
    }
}
