package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.service.CurrentUser;
import org.example.posinventorysystem.navigation.Ui;

import java.util.List;

/** Left navigation menu shared by every page (included with fx:include in each page FXML). */
public class SidebarController {
    @FXML private Button navDashboard, navPos, navSalesHistory, navReturns, navCustomers, navProducts,
            navInventory, navPurchases, navSuppliers, navReports, navUsers, navSettings, logoutButton;
    @FXML private Label sidebarUserName, sidebarUserRole;

    @FXML
    private void initialize() {
        navDashboard.setOnAction(e -> go(View.DASHBOARD));
        navPos.setOnAction(e -> go(View.NEW_SALE));
        navSalesHistory.setOnAction(e -> go(View.SALES));
        navReturns.setOnAction(e -> go(View.RETURNS));
        navCustomers.setOnAction(e -> go(View.CUSTOMERS));
        navProducts.setOnAction(e -> go(View.PRODUCTS));
        navInventory.setOnAction(e -> go(View.INVENTORY));
        navPurchases.setOnAction(e -> go(View.PURCHASES));
        navSuppliers.setOnAction(e -> go(View.SUPPLIERS));
        navReports.setOnAction(e -> go(View.REPORTS));
        navUsers.setOnAction(e -> go(View.USERS));
        navSettings.setOnAction(e -> go(View.SETTINGS));
        logoutButton.setOnAction(e -> logout());
        for (Button b : List.of(navDashboard, navPos, navSalesHistory, navReturns, navCustomers, navProducts, navInventory,
                navPurchases, navSuppliers, navReports, navUsers, navSettings, logoutButton)) {
            b.setFocusTraversable(false);   // no focus ring on the menu after a page opens
        }

        // who is logged in
        if (CurrentUser.isLoggedIn()) {
            String name = CurrentUser.getUser().getFullName();
            sidebarUserName.setText(name);
            sidebarUserRole.setText(CurrentUser.isAdmin() ? "Administrator" : Ui.capitalize(CurrentUser.getRoleName()));
            Node profileBox = sidebarUserName.getParent().getParent();
            if (profileBox instanceof Parent p && p.lookup(".avatar") instanceof Label avatar) {
                avatar.setText(initials(name));
            }
        }

        // The cashier only sees the selling screens; the rest is administrator-only in the services.
        boolean admin = CurrentUser.isAdmin();
        for (Button b : List.of(navDashboard, navCustomers, navProducts, navInventory, navPurchases, navSuppliers,
                navReports, navUsers, navSettings)) {
            Ui.show(b, admin);
        }
        if (navDashboard.getParent() instanceof Pane menu) {
            for (Node n : menu.getChildren()) {
                if (n instanceof Label l && ("STOCK".equals(l.getText()) || "MANAGE".equals(l.getText()))) {
                    Ui.show(l, admin);
                }
            }
        }
        // the FXML marks Dashboard as active by default; every page then calls setActive()
        navDashboard.getStyleClass().remove("nav-item-active");
    }

    /** Highlights the menu item that belongs to the given page. */
    public void setActive(View view) {
        for (Button b : List.of(navDashboard, navPos, navSalesHistory, navReturns, navCustomers, navProducts,
                navInventory, navPurchases, navSuppliers, navReports, navUsers, navSettings)) {
            b.getStyleClass().remove("nav-item-active");
        }
        Button active = switch (view) {
            case DASHBOARD -> navDashboard;
            case NEW_SALE -> navPos;
            case SALES, SALE_DETAILS -> navSalesHistory;
            case RETURNS -> navReturns;
            case CUSTOMERS -> navCustomers;
            case PRODUCTS, CATEGORIES, UNITS -> navProducts;
            case INVENTORY -> navInventory;
            case PURCHASES, NEW_PURCHASE, PURCHASE_DETAILS -> navPurchases;
            case SUPPLIERS -> navSuppliers;
            case REPORTS -> navReports;
            case USERS -> navUsers;
            case SETTINGS -> navSettings;
            default -> null;
        };
        if (active != null) active.getStyleClass().add("nav-item-active");
    }

    private void go(View view) {
        if (Navigator.current() == view) return;
        Navigator.show(view);
    }

    private void logout() {
        if (!Ui.confirm("Sign out", "Do you want to sign out?")) return;
        AppContext.get().auth.logout();
        AppContext.get().clearSettings();
        Navigator.show(View.LOGIN);
    }

    private static String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        String s = parts.length == 1 ? parts[0].substring(0, 1) : parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1);
        return s.toUpperCase();
    }
}