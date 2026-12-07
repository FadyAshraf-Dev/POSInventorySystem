package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.model.Unit;
import org.example.posinventorysystem.navigation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Products page (admin): catalog with search, filters, add / edit / delete, activate and stock adjustment. */
public class ProductsController extends PageController {
    private static final Category ALL_CATEGORIES = new Category(null, "All categories");

    @FXML private Label productsSubtitleLabel, productCountLabel, pageInfoLabel;
    @FXML private Button manageCategoriesButton, manageUnitsButton, addProductButton, prevPageButton, nextPageButton;
    @FXML private TextField productSearchField;
    @FXML private ComboBox<Category> categoryFilterCombo;
    @FXML private ComboBox<String> stockFilterCombo;
    @FXML private TableView<Product> productsTable;
    @FXML private TableColumn<Product, String> barcodeCol, productNameCol, categoryCol, unitCol, costPriceCol,
            sellingPriceCol, quantityCol, reorderLevelCol;
    @FXML private TableColumn<Product, Product> stockStatusCol, actionsCol;

    private Pager<Product> pager;
    private List<Product> all = List.of();
    private final Map<Integer, String> categoryNames = new HashMap<>();
    private final Map<Integer, String> unitNames = new HashMap<>();
    private String pendingSearch;

    @FXML
    private void initialize() {
        setupChrome(View.PRODUCTS);
        pager = new Pager<>(productsTable, pageInfoLabel, prevPageButton, nextPageButton, "product");

        Ui.textColumn(barcodeCol, p -> Ui.orDash(p.getBarcode()));
        Ui.textColumn(productNameCol, p -> p.isActive() ? p.getProductName() : p.getProductName() + " (inactive)");
        Ui.textColumn(categoryCol, p -> categoryNames.getOrDefault(p.getCategoryId(), "-"));
        Ui.textColumn(unitCol, p -> unitNames.getOrDefault(p.getUnitId(), "-"));
        Ui.numberColumn(costPriceCol, p -> Ui.money(p.getCostPrice()));
        Ui.numberColumn(sellingPriceCol, p -> Ui.money(p.getSellingPrice()));
        Ui.numberColumn(quantityCol, p -> String.valueOf(p.getQuantityInStock()));
        Ui.numberColumn(reorderLevelCol, p -> String.valueOf(p.getReorderLevel()));
        Ui.badgeColumn(stockStatusCol, Ui::stockText, Ui::stockBadge);
        Ui.actionsColumn(actionsCol, p -> List.of(Ui.editButton(() -> openForm(p)), Ui.deleteButton(() -> delete(p))));

        categoryFilterCombo.setConverter(Ui.converter(Category::getCategoryName));
        Ui.fillFilter(stockFilterCombo, "All stock levels", List.of("In stock", "Low stock", "Out of stock"));
        categoryFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        stockFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        productSearchField.textProperty().addListener((o, a, b) -> applyFilter());

        addProductButton.setOnAction(e -> openForm(null));
        manageCategoriesButton.setOnAction(e -> Navigator.show(View.CATEGORIES));
        manageUnitsButton.setOnAction(e -> Navigator.show(View.UNITS));

        // right click: the actions that have no button
        productsTable.setRowFactory(tv -> {
            TableRow<Product> row = new TableRow<>();
            MenuItem toggle = new MenuItem();
            MenuItem adjust = new MenuItem("Adjust stock...");
            adjust.setOnAction(e -> adjustStock(row.getItem()));
            toggle.setOnAction(e -> toggleActive(row.getItem()));
            ContextMenu menu = new ContextMenu(adjust, toggle);
            row.itemProperty().addListener((o, a, p) -> {
                if (p != null) toggle.setText(p.isActive() ? "Deactivate product" : "Activate product");
            });
            row.emptyProperty().addListener((o, was, empty) -> row.setContextMenu(empty ? null : menu));
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) openForm(row.getItem()); });
            return row;
        });
        reload();
    }

    /** Pre-fills the search box (used by the global search in the top bar). */
    public void setSearch(String term) {
        productSearchField.setText(term);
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
            productsSubtitleLabel.setText("Manage the product catalog, prices and stock levels");
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = productSearchField.getText() == null ? "" : productSearchField.getText().trim().toLowerCase();
        Category cat = categoryFilterCombo.getValue();
        String stock = stockFilterCombo.getValue();
        List<Product> shown = all.stream()
                .filter(p -> t.isEmpty() || p.getProductName().toLowerCase().contains(t)
                        || (p.getBarcode() != null && p.getBarcode().toLowerCase().contains(t)))
                .filter(p -> cat == null || cat.getCategoryId() == null || cat.getCategoryId().equals(p.getCategoryId()))
                .filter(p -> stock == null || stock.startsWith("All ") || Ui.stockText(p).equals(stock))
                .toList();
        pager.setItems(shown);
        productCountLabel.setText(Ui.plural(shown.size(), "product"));
    }

    private void openForm(Product product) {
        ProductFormController form = Navigator.openDialog(View.PRODUCT_FORM, Navigator.stage(),
                (ProductFormController c) -> c.setProduct(product));
        if (form.isSaved()) reload();
    }

    private void delete(Product p) {
        if (!Ui.confirm("Delete product", "Delete \"" + p.getProductName() + "\"?")) return;
        Async.runVoid(() -> AppContext.get().products.delete(p.getProductId()), this::reload);
    }

    private void toggleActive(Product p) {
        if (p == null) return;
        Async.runVoid(() -> {
            if (p.isActive()) AppContext.get().products.deactivate(p.getProductId());
            else AppContext.get().products.activate(p.getProductId());
        }, this::reload);
    }

    private void adjustStock(Product p) {
        if (p == null) return;
        Ui.prompt("Adjust stock", p.getProductName() + " (now " + p.getQuantityInStock() + ")",
                "Change (+ adds, - removes):").ifPresent(txt -> {
            int change;
            try {
                change = Ui.parseInt(txt.startsWith("+") ? txt.substring(1) : txt, "Change");
            } catch (IllegalArgumentException ex) {
                Ui.error(ex.getMessage());
                return;
            }
            Ui.prompt("Adjust stock", "Reason for the adjustment", "Reason:").ifPresent(reason ->
                    Async.runVoid(() -> AppContext.get().inventory.adjustStock(p.getProductId(), change, reason), this::reload));
        });
    }
}
