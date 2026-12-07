package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.model.Unit;
import org.example.posinventorysystem.navigation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Inventory page (admin): read-only stock monitoring with the stock status of every product. */
public class InventoryController extends PageController {
    private static final Category ALL_CATEGORIES = new Category(null, "All categories");

    @FXML private Label inventorySubtitleLabel, totalProductsValue, totalStockValue, lowStockValue, outOfStockValue,
            inventoryCountLabel, pageInfoLabel;
    @FXML private TextField inventorySearchField;
    @FXML private ComboBox<Category> categoryFilterCombo;
    @FXML private ComboBox<String> stockStatusFilterCombo;
    @FXML private Button refreshButton, prevPageButton, nextPageButton;
    @FXML private TableView<Product> inventoryTable;
    @FXML private TableColumn<Product, String> productNameCol, barcodeCol, categoryCol, unitCol, quantityCol, minStockCol;
    @FXML private TableColumn<Product, Product> stockStatusCol;

    private Pager<Product> pager;
    private List<Product> all = List.of();
    private final Map<Integer, String> categoryNames = new HashMap<>();
    private final Map<Integer, String> unitNames = new HashMap<>();

    @FXML
    private void initialize() {
        setupChrome(View.INVENTORY);
        pager = new Pager<>(inventoryTable, pageInfoLabel, prevPageButton, nextPageButton, "product");

        Ui.textColumn(productNameCol, Product::getProductName);
        Ui.textColumn(barcodeCol, p -> Ui.orDash(p.getBarcode()));
        Ui.textColumn(categoryCol, p -> categoryNames.getOrDefault(p.getCategoryId(), "-"));
        Ui.textColumn(unitCol, p -> unitNames.getOrDefault(p.getUnitId(), "-"));
        Ui.numberColumn(quantityCol, p -> String.valueOf(p.getQuantityInStock()));
        Ui.numberColumn(minStockCol, p -> String.valueOf(p.getReorderLevel()));
        Ui.badgeColumn(stockStatusCol, Ui::stockText, Ui::stockBadge);

        categoryFilterCombo.setConverter(Ui.converter(Category::getCategoryName));
        Ui.fillFilter(stockStatusFilterCombo, "All status", List.of("In stock", "Low stock", "Out of stock"));
        categoryFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        stockStatusFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        inventorySearchField.textProperty().addListener((o, a, b) -> applyFilter());
        refreshButton.setOnAction(e -> reload());
        reload();
    }

    private void reload() {
        record Data(List<Product> products, List<Category> categories, List<Unit> units) { }
        Async.run(() -> new Data(AppContext.get().products.getAll(), AppContext.get().categories.getAll(),
                AppContext.get().units.getAll()), d -> {
            all = d.products();
            categoryNames.clear();
            unitNames.clear();
            d.categories().forEach(c -> categoryNames.put(c.getCategoryId(), c.getCategoryName()));
            d.units().forEach(u -> unitNames.put(u.getUnitId(), u.getUnitName()));

            Category selected = categoryFilterCombo.getValue();
            Ui.fillFilter(categoryFilterCombo, ALL_CATEGORIES, d.categories());
            if (selected != null && selected.getCategoryId() != null) {
                d.categories().stream().filter(c -> c.getCategoryId().equals(selected.getCategoryId())).findFirst()
                        .ifPresent(c -> categoryFilterCombo.getSelectionModel().select(c));
            }

            totalProductsValue.setText(String.valueOf(all.size()));
            totalStockValue.setText(String.valueOf(all.stream().mapToInt(Product::getQuantityInStock).sum()));
            lowStockValue.setText(String.valueOf(all.stream().filter(p -> "low".equals(Ui.stockLevel(p))).count()));
            outOfStockValue.setText(String.valueOf(all.stream().filter(p -> "out".equals(Ui.stockLevel(p))).count()));
            inventorySubtitleLabel.setText("Monitor stock levels and spot products that need restocking");
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = inventorySearchField.getText() == null ? "" : inventorySearchField.getText().trim().toLowerCase();
        Category cat = categoryFilterCombo.getValue();
        String status = stockStatusFilterCombo.getValue();
        List<Product> shown = all.stream()
                .filter(p -> t.isEmpty() || p.getProductName().toLowerCase().contains(t)
                        || (p.getBarcode() != null && p.getBarcode().toLowerCase().contains(t)))
                .filter(p -> cat == null || cat.getCategoryId() == null || cat.getCategoryId().equals(p.getCategoryId()))
                .filter(p -> status == null || status.startsWith("All ") || Ui.stockText(p).equals(status))
                .toList();
        pager.setItems(shown);
        inventoryCountLabel.setText(Ui.plural(shown.size(), "product"));
    }
}
