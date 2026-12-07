package org.example.posinventorysystem.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.model.Supplier;
import org.example.posinventorysystem.service.dto.PurchaseLine;
import org.example.posinventorysystem.service.dto.PurchaseRequest;
import org.example.posinventorysystem.navigation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** New purchase (admin): pick a supplier, add products with quantity and unit cost, save with PurchaseService. */
public class NewPurchaseController extends PageController {
    /** One line of the purchase cart. */
    private static final class Line {
        final Product product;
        int quantity = 1;
        BigDecimal unitCost;

        Line(Product product) {
            this.product = product;
            this.unitCost = product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice();
        }

        BigDecimal total() {
            return unitCost.multiply(BigDecimal.valueOf(quantity));
        }
    }

    @FXML private Button backToPurchasesButton, clearSupplierButton, addProductButton, cancelPurchaseButton, completePurchaseButton;
    @FXML private Label newPurchaseSubtitleLabel, supplierNameValue, supplierPhoneValue, supplierAddressValue, supplierErrorLabel,
            purchaseItemCountLabel, referenceNumberValue, purchaseDateValue, summarySupplierValue, productLinesValue,
            totalQuantityValue, subtotalValue, currencyLabel, grandTotalValue, purchaseErrorLabel, completePurchaseHintLabel;
    @FXML private ComboBox<Supplier> supplierCombo;
    @FXML private TextField productSearchField;
    @FXML private TableView<Product> productResultsTable;
    @FXML private TableColumn<Product, String> resultProductNameCol, resultBarcodeCol, resultCurrentStockCol, resultCostPriceCol;
    @FXML private TableColumn<Product, Product> resultActionsCol;
    @FXML private TableView<Line> purchaseItemsTable;
    @FXML private TableColumn<Line, String> itemProductCol, itemBarcodeCol, itemCurrentStockCol, itemQuantityCol,
            itemUnitCostCol, itemLineTotalCol;
    @FXML private TableColumn<Line, Line> itemActionsCol;

    private List<Product> products = List.of();
    private FilteredList<Supplier> supplierItems;
    private final ObservableList<Line> lines = FXCollections.observableArrayList();
    private boolean settingSupplier;

    @FXML
    private void initialize() {
        setupChrome(View.NEW_PURCHASE);
        currencyLabel.setText(AppContext.get().currency());
        purchaseDateValue.setText(Ui.dateTime(LocalDateTime.now()));
        referenceNumberValue.setText("Generated when saved");
        Async.run(() -> AppContext.get().purchases.generateReferenceNo(), referenceNumberValue::setText, err -> { });

        // --- supplier (editable combo: type a name or phone to filter) ---
        supplierCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Supplier s) { return s == null ? "" : s.getSupplierName(); }
            @Override public Supplier fromString(String text) { return supplierCombo.getValue(); }
        });
        supplierCombo.getEditor().textProperty().addListener((o, old, text) -> {
            if (settingSupplier || supplierItems == null) return;
            Supplier selected = supplierCombo.getValue();
            if (selected != null && selected.getSupplierName().equals(text)) return;
            String t = text == null ? "" : text.trim().toLowerCase();
            supplierItems.setPredicate(s -> t.isEmpty() || s.getSupplierName().toLowerCase().contains(t)
                    || (s.getPhone() != null && s.getPhone().toLowerCase().contains(t)));
            if (!supplierItems.isEmpty() && supplierCombo.getScene() != null) supplierCombo.show();
        });
        supplierCombo.valueProperty().addListener((o, a, s) -> showSupplier(s));
        clearSupplierButton.setOnAction(e -> {
            settingSupplier = true;
            supplierCombo.setValue(null);
            supplierCombo.getEditor().clear();
            settingSupplier = false;
            if (supplierItems != null) supplierItems.setPredicate(x -> true);
            showSupplier(null);
        });

        // --- product search results ---
        Ui.textColumn(resultProductNameCol, p -> p.isActive() ? p.getProductName() : p.getProductName() + " (inactive)");
        Ui.textColumn(resultBarcodeCol, p -> Ui.orDash(p.getBarcode()));
        Ui.numberColumn(resultCurrentStockCol, p -> String.valueOf(p.getQuantityInStock()));
        Ui.numberColumn(resultCostPriceCol, p -> Ui.money(p.getCostPrice()));
        Ui.actionsColumn(resultActionsCol, p -> List.of(Ui.addButton(() -> addProduct(p))));
        productSearchField.textProperty().addListener((o, a, b) -> filterProducts());
        productSearchField.setOnAction(e -> {
            if (productResultsTable.getItems().size() == 1) addProduct(productResultsTable.getItems().get(0));
        });
        addProductButton.setOnAction(e -> {
            Product p = productResultsTable.getSelectionModel().getSelectedItem();
            if (p != null) addProduct(p);
        });
        productResultsTable.setRowFactory(tv -> {
            TableRow<Product> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) addProduct(row.getItem()); });
            return row;
        });

        // --- cart ---
        purchaseItemsTable.setItems(lines);
        Ui.textColumn(itemProductCol, l -> l.product.getProductName());
        Ui.textColumn(itemBarcodeCol, l -> Ui.orDash(l.product.getBarcode()));
        Ui.numberColumn(itemCurrentStockCol, l -> String.valueOf(l.product.getQuantityInStock()));
        Ui.inputColumn(itemQuantityCol, l -> String.valueOf(l.quantity), (l, text) -> {
            try {
                int q = Ui.parseInt(text, "Quantity");
                if (q <= 0) throw new IllegalArgumentException("Quantity must be greater than zero.");
                l.quantity = q;
                Ui.showMessage(purchaseErrorLabel, null);
            } catch (IllegalArgumentException ex) {
                Ui.showMessage(purchaseErrorLabel, ex.getMessage());
            }
            refreshCart();
        });
        Ui.inputColumn(itemUnitCostCol, l -> l.unitCost.toPlainString(), (l, text) -> {
            try {
                BigDecimal c = Ui.parseMoney(text, "Unit cost");
                if (c.signum() < 0) throw new IllegalArgumentException("Unit cost cannot be negative.");
                l.unitCost = c;
                Ui.showMessage(purchaseErrorLabel, null);
            } catch (IllegalArgumentException ex) {
                Ui.showMessage(purchaseErrorLabel, ex.getMessage());
            }
            refreshCart();
        });
        Ui.numberColumn(itemLineTotalCol, l -> Ui.money(l.total()));
        Ui.actionsColumn(itemActionsCol, l -> List.of(Ui.deleteButton(() -> { lines.remove(l); refreshCart(); })));

        backToPurchasesButton.setOnAction(e -> leave());
        cancelPurchaseButton.setOnAction(e -> leave());
        completePurchaseButton.setOnAction(e -> complete());
        refreshCart();
        showSupplier(null);
        Ui.show(supplierErrorLabel, false);

        // data
        Async.run(() -> AppContext.get().suppliers.search(null), list -> {
            supplierItems = new FilteredList<>(FXCollections.observableArrayList(list), s -> true);
            supplierCombo.setItems(supplierItems);
        });
        Async.run(() -> AppContext.get().products.getAll(), list -> {
            products = list;
            filterProducts();
        });
    }

    private void showSupplier(Supplier s) {
        supplierNameValue.setText(s == null ? "No supplier selected" : s.getSupplierName());
        supplierPhoneValue.setText(s == null ? "-" : Ui.orDash(s.getPhone()));
        supplierAddressValue.setText(s == null ? "-" : Ui.orDash(s.getAddress()));
        summarySupplierValue.setText(s == null ? "No supplier selected" : s.getSupplierName());
        if (s != null) Ui.show(supplierErrorLabel, false);
        updateHint();
    }

    private void filterProducts() {
        String t = productSearchField.getText() == null ? "" : productSearchField.getText().trim().toLowerCase();
        List<Product> shown = products.stream()
                .filter(p -> t.isEmpty() || p.getProductName().toLowerCase().contains(t)
                        || (p.getBarcode() != null && p.getBarcode().toLowerCase().contains(t)))
                .limit(50).toList();
        productResultsTable.setItems(FXCollections.observableArrayList(shown));
    }

    private void addProduct(Product p) {
        for (Line l : lines) {
            if (l.product.getProductId().equals(p.getProductId())) {
                l.quantity++;
                refreshCart();
                return;
            }
        }
        lines.add(new Line(p));
        refreshCart();
    }

    private void refreshCart() {
        purchaseItemsTable.refresh();
        int qty = lines.stream().mapToInt(l -> l.quantity).sum();
        BigDecimal total = lines.stream().map(Line::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        purchaseItemCountLabel.setText(Ui.plural(lines.size(), "item"));
        productLinesValue.setText(String.valueOf(lines.size()));
        totalQuantityValue.setText(String.valueOf(qty));
        subtotalValue.setText(Ui.money(total));
        grandTotalValue.setText(Ui.money(total));
        updateHint();
    }

    private void updateHint() {
        boolean ready = supplierCombo.getValue() != null && !lines.isEmpty();
        completePurchaseHintLabel.setText(ready ? "Saving adds the quantities to the stock."
                : "Choose a supplier and add at least one product.");
    }

    private void leave() {
        if (!lines.isEmpty() && !Ui.confirm("Discard purchase", "Discard this purchase?")) return;
        Navigator.show(View.PURCHASES);
    }

    private void complete() {
        Supplier supplier = supplierCombo.getValue();
        if (supplier == null) {
            Ui.showMessage(supplierErrorLabel, "Select a supplier to continue.");
            return;
        }
        if (lines.isEmpty()) {
            Ui.showMessage(purchaseErrorLabel, "Add at least one product to the purchase.");
            return;
        }
        PurchaseRequest req = new PurchaseRequest(supplier.getSupplierId(),
                lines.stream().map(l -> new PurchaseLine(l.product.getProductId(), l.quantity, l.unitCost)).toList());
        completePurchaseButton.setDisable(true);
        Async.run(() -> AppContext.get().purchases.createPurchase(req), id -> {
            Ui.info("Purchase saved", "The purchase was saved and the stock was updated.");
            Navigator.<PurchaseDetailsController>show(View.PURCHASE_DETAILS, c -> c.load(id));
        }, err -> {
            completePurchaseButton.setDisable(false);
            Ui.showMessage(purchaseErrorLabel, Ui.message(err));
        });
    }
}
