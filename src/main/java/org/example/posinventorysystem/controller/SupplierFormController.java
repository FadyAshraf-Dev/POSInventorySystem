package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.model.Supplier;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.FormMode;
import org.example.posinventorysystem.navigation.Ui;

/** Add / Edit / View supplier dialog (name, phone and address are required by this form). */
public class SupplierFormController {
    @FXML private Label formTitleLabel, formSubtitleLabel, nameRequiredMark, phoneRequiredMark, addressRequiredMark,
            nameErrorLabel, phoneErrorLabel, addressErrorLabel, requiredHintLabel, formErrorLabel;
    @FXML private Button closeFormButton, cancelSupplierButton, saveSupplierButton;
    @FXML private TextField supplierNameField, phoneField;
    @FXML private TextArea addressArea;

    private Supplier editing;
    private boolean saved;

    @FXML
    private void initialize() {
        closeFormButton.setOnAction(e -> Ui.closeWindow(saveSupplierButton));
        cancelSupplierButton.setOnAction(e -> Ui.closeWindow(saveSupplierButton));
        saveSupplierButton.setOnAction(e -> save());
        supplierNameField.textProperty().addListener((o, a, b) -> clear(supplierNameField, nameErrorLabel));
        phoneField.textProperty().addListener((o, a, b) -> clear(phoneField, phoneErrorLabel));
        addressArea.textProperty().addListener((o, a, b) -> clear(addressArea, addressErrorLabel));
    }

    public void setSupplier(Supplier supplier, FormMode mode) {
        this.editing = supplier;
        if (supplier != null) {
            supplierNameField.setText(supplier.getSupplierName());
            phoneField.setText(supplier.getPhone() == null ? "" : supplier.getPhone());
            addressArea.setText(supplier.getAddress() == null ? "" : supplier.getAddress());
        }
        switch (mode) {
            case ADD -> {
                formTitleLabel.setText("Add Supplier");
                formSubtitleLabel.setText("Fill in the supplier details below");
            }
            case EDIT -> {
                formTitleLabel.setText("Edit Supplier");
                formSubtitleLabel.setText("Update the supplier details below");
            }
            case VIEW -> {
                formTitleLabel.setText("Supplier Details");
                formSubtitleLabel.setText("Read-only view of this supplier");
                supplierNameField.setEditable(false);
                phoneField.setEditable(false);
                addressArea.setEditable(false);
                Ui.show(saveSupplierButton, false);
                Ui.show(requiredHintLabel, false);
                Ui.show(nameRequiredMark, false);
                Ui.show(phoneRequiredMark, false);
                Ui.show(addressRequiredMark, false);
                cancelSupplierButton.setText("Close");
            }
        }
    }

    public boolean isSaved() {
        return saved;
    }

    private void save() {
        String name = supplierNameField.getText() == null ? "" : supplierNameField.getText().trim();
        String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();
        String address = addressArea.getText() == null ? "" : addressArea.getText().trim();

        boolean ok = true;
        if (name.isEmpty()) { mark(supplierNameField, nameErrorLabel, null); ok = false; }
        if (phone.isEmpty()) { mark(phoneField, phoneErrorLabel, "Phone is required"); ok = false; }
        else if (!phone.matches("[0-9+()\\-\\s]{7,20}")) { mark(phoneField, phoneErrorLabel, "Enter a valid phone number (e.g. 01234567890)"); ok = false; }
        if (address.isEmpty()) { mark(addressArea, addressErrorLabel, null); ok = false; }
        if (!ok) return;

        Supplier s = new Supplier();
        s.setSupplierId(editing == null ? null : editing.getSupplierId());
        s.setSupplierName(name);
        s.setPhone(phone);
        s.setAddress(address);

        saveSupplierButton.setDisable(true);
        Async.runVoid(() -> {
            if (editing == null) AppContext.get().suppliers.add(s); else AppContext.get().suppliers.update(s);
        }, () -> {
            saved = true;
            Ui.closeWindow(saveSupplierButton);
        }, err -> {
            saveSupplierButton.setDisable(false);
            Ui.showMessage(formErrorLabel, Ui.message(err));
        });
    }

    private void mark(Control field, Label error, String text) {
        Ui.setInvalid(field, true);
        if (text != null) error.setText(text);
        Ui.show(error, true);
    }

    private void clear(Control field, Label error) {
        Ui.setInvalid(field, false);
        Ui.show(error, false);
        Ui.showMessage(formErrorLabel, null);
    }
}
