package org.example.posinventorysystem.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.model.Unit;
import org.example.posinventorysystem.ui.Async;
import org.example.posinventorysystem.ui.Ui;

import java.math.BigDecimal;
import java.util.List;

/** Add / Edit product dialog. Stock of an existing product is changed with "Adjust stock", not here. */
public class ProductFormController {
    @FXML private Label formTitleLabel, formErrorLabel;
    @FXML private Button closeFormButton, cancelProductButton, saveProductButton;
    @FXML private TextField productNameField, barcodeField, costPriceField, sellingPriceField, quantityField, reorderLevelField;
    @FXML private ComboBox<Category> categoryCombo;
    @FXML private ComboBox<Unit> unitCombo;

    private Product editing;
    private boolean saved;

    @FXML
    private void initialize() {
        categoryCombo.setConverter(Ui.converter(Category::getCategoryName));
        unitCombo.setConverter(Ui.converter(Unit::getUnitName));
        closeFormButton.setOnAction(e -> Ui.closeWindow(saveProductButton));
        cancelProductButton.setOnAction(e -> Ui.closeWindow(saveProductButton));
        saveProductButton.setOnAction(e -> save());
        for (TextInputControl f : List.of(productNameField, barcodeField, costPriceField, sellingPriceField,
                quantityField, reorderLevelField)) {
            f.textProperty().addListener((o, a, b) -> Ui.showMessage(formErrorLabel, null));
        }
        quantityField.setText("0");
        reorderLevelField.setText("0");
        setProduct(null);
    }

    /** null = add a new product. */
    public void setProduct(Product product) {
        this.editing = product;
        boolean add = product == null;
        formTitleLabel.setText(add ? "Add Product" : "Edit Product");
        if (!add) {
            productNameField.setText(product.getProductName());
            barcodeField.setText(product.getBarcode() == null ? "" : product.getBarcode());
            costPriceField.setText(product.getCostPrice().toPlainString());
            sellingPriceField.setText(product.getSellingPrice().toPlainString());
            quantityField.setText(String.valueOf(product.getQuantityInStock()));
            reorderLevelField.setText(String.valueOf(product.getReorderLevel()));
            // the service ignores the quantity on update (stock only changes through movements)
            quantityField.setDisable(true);
            quantityField.setTooltip(new Tooltip("Use \"Adjust stock\" on the Products page to change the stock."));
        }
        Async.run(() -> new Object[]{AppContext.get().categories.getAll(), AppContext.get().units.getAll()}, data -> {
            @SuppressWarnings("unchecked") List<Category> cats = (List<Category>) data[0];
            @SuppressWarnings("unchecked") List<Unit> units = (List<Unit>) data[1];
            categoryCombo.setItems(FXCollections.observableArrayList(cats));
            unitCombo.setItems(FXCollections.observableArrayList(units));
            if (!add) {
                cats.stream().filter(c -> c.getCategoryId().equals(product.getCategoryId())).findFirst()
                        .ifPresent(c -> categoryCombo.getSelectionModel().select(c));
                units.stream().filter(u -> u.getUnitId().equals(product.getUnitId())).findFirst()
                        .ifPresent(u -> unitCombo.getSelectionModel().select(u));
            }
        });
    }

    public boolean isSaved() {
        return saved;
    }

    private void save() {
        Product p = new Product();
        try {
            p.setProductId(editing == null ? null : editing.getProductId());
            p.setProductName(productNameField.getText() == null ? "" : productNameField.getText().trim());
            p.setBarcode(barcodeField.getText() == null ? null : barcodeField.getText().trim());
            p.setCategoryId(categoryCombo.getValue() == null ? null : categoryCombo.getValue().getCategoryId());
            p.setUnitId(unitCombo.getValue() == null ? null : unitCombo.getValue().getUnitId());
            BigDecimal cost = Ui.parseMoney(costPriceField.getText(), "Cost price");
            BigDecimal price = Ui.parseMoney(sellingPriceField.getText(), "Selling price");
            p.setCostPrice(cost);
            p.setSellingPrice(price);
            p.setQuantityInStock(Ui.parseInt(quantityField.getText(), "Quantity"));
            p.setReorderLevel(Ui.parseInt(reorderLevelField.getText(), "Reorder level"));
            p.setActive(editing == null || editing.isActive());
        } catch (IllegalArgumentException ex) {
            Ui.showMessage(formErrorLabel, ex.getMessage());
            return;
        }

        saveProductButton.setDisable(true);
        Async.runVoid(() -> {
            if (editing == null) AppContext.get().products.add(p); else AppContext.get().products.update(p);
        }, () -> {
            saved = true;
            Ui.closeWindow(saveProductButton);
        }, err -> {
            saveProductButton.setDisable(false);
            Ui.showMessage(formErrorLabel, Ui.message(err));
        });
    }
}
