package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.service.CurrentUser;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

import java.util.List;

/** Top bar shared by every page: page title, sidebar toggle, global search and the low-stock bell. */
public class TopbarController {
    @FXML private Button toggleSidebarButton, notificationsButton;
    @FXML private Label pageTitleLabel, notificationBadge;
    @FXML private TextField globalSearchField;
    @FXML private StackPane bellPane;

    private Node sidebarNode;
    private List<Product> lowStock = List.of();

    @FXML
    private void initialize() {
        Ui.show(notificationBadge, false);
        toggleSidebarButton.setOnAction(e -> {
            if (sidebarNode != null) Ui.show(sidebarNode, !sidebarNode.isVisible());
        });
        globalSearchField.setOnAction(e -> search(globalSearchField.getText()));
        notificationsButton.setOnAction(e -> showLowStock());
        loadLowStock();
    }

    /** Called by every page controller: sets the title and tells the bar which node is the sidebar. */
    public void setup(String title, Node sidebar) {
        pageTitleLabel.setText(title);
        this.sidebarNode = sidebar;
    }

    private void loadLowStock() {
        if (!CurrentUser.isLoggedIn()) return;
        Async.run(() -> AppContext.get().inventory.getLowStockAlerts(), list -> {
            lowStock = list;
            Ui.show(notificationBadge, !list.isEmpty());
            notificationBadge.setText(String.valueOf(list.size()));
        }, err -> { /* the bell is optional: ignore errors here, the page itself reports them */ });
    }

    private void showLowStock() {
        if (lowStock.isEmpty()) {
            Ui.info("Stock alerts", "All products are above their reorder level.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        int shown = 0;
        for (Product p : lowStock) {
            if (shown++ == 12) { sb.append("... and ").append(lowStock.size() - 12).append(" more"); break; }
            sb.append(p.getQuantityInStock() == 0 ? "OUT   " : "LOW   ")
              .append(p.getProductName()).append("  (").append(p.getQuantityInStock())
              .append(" left, reorder at ").append(p.getReorderLevel()).append(")\n");
        }
        Ui.info("Stock alerts (" + lowStock.size() + ")", sb.toString().trim());
    }

    private void search(String term) {
        if (term == null || term.isBlank()) return;
        String t = term.trim();
        // Invoice numbers have the exact form INV-YYYY-NNNN. A product may legitimately
        // start with "INV", so a prefix alone must not hijack the global search.
        if (t.matches("(?i)^INV-\\d{4}-\\d+$")) {
            Navigator.<SalesController>show(View.SALES, c -> c.setSearch(t));
        } else if (CurrentUser.isAdmin()) {
            Navigator.<ProductsController>show(View.PRODUCTS, c -> c.setSearch(t));
        } else {
            Navigator.<NewSaleController>show(View.NEW_SALE, c -> c.setProductSearch(t));
        }
    }
}
