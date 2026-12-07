package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.model.Customer;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.FormMode;
import org.example.posinventorysystem.navigation.Ui;

/** Add / Edit / View customer dialog. */
public class CustomerFormController {
    @FXML private Label formTitleLabel, formSubtitleLabel, nameRequiredMark, nameErrorLabel, phoneErrorLabel,
            addressErrorLabel, requiredHintLabel, formErrorLabel;
    @FXML private Button closeFormButton, cancelCustomerButton, saveCustomerButton;
    @FXML private TextField customerNameField, phoneField;
    @FXML private TextArea addressArea;

    private Customer editing;
    private boolean saved;

    @FXML
    private void initialize() {
        closeFormButton.setOnAction(e -> Ui.closeWindow(saveCustomerButton));
        cancelCustomerButton.setOnAction(e -> Ui.closeWindow(saveCustomerButton));
        saveCustomerButton.setOnAction(e -> save());
        customerNameField.textProperty().addListener((o, a, b) -> clear(customerNameField, nameErrorLabel));
        phoneField.textProperty().addListener((o, a, b) -> clear(phoneField, phoneErrorLabel));
        addressArea.textProperty().addListener((o, a, b) -> clear(addressArea, addressErrorLabel));
    }

    public void setCustomer(Customer customer, FormMode mode) {
        this.editing = customer;
        if (customer != null) {
            customerNameField.setText(customer.getCustomerName());
            phoneField.setText(customer.getPhone() == null ? "" : customer.getPhone());
            addressArea.setText(customer.getAddress() == null ? "" : customer.getAddress());
        }
        switch (mode) {
            case ADD -> {
                formTitleLabel.setText("Add Customer");
                formSubtitleLabel.setText("Fill in the customer details below");
            }
            case EDIT -> {
                formTitleLabel.setText("Edit Customer");
                formSubtitleLabel.setText("Update the customer details below");
            }
            case VIEW -> {
                formTitleLabel.setText("Customer Details");
                formSubtitleLabel.setText("Read-only view of this customer");
                customerNameField.setEditable(false);
                phoneField.setEditable(false);
                addressArea.setEditable(false);
                if (phoneField.getText().isBlank()) phoneField.setPromptText("-");
                if (addressArea.getText().isBlank()) addressArea.setPromptText("-");
                Ui.show(saveCustomerButton, false);
                Ui.show(requiredHintLabel, false);
                Ui.show(nameRequiredMark, false);
                cancelCustomerButton.setText("Close");
            }
        }
    }

    public boolean isSaved() {
        return saved;
    }

    private void save() {
        String name = customerNameField.getText() == null ? "" : customerNameField.getText().trim();
        String phone = phoneField.getText() == null ? "" : phoneField.getText().trim();
        String address = addressArea.getText() == null ? "" : addressArea.getText().trim();

        boolean ok = true;
        if (name.isEmpty()) { mark(customerNameField, nameErrorLabel); ok = false; }
        if (!phone.isEmpty() && !phone.matches("[0-9+()\\-\\s]{7,20}")) { mark(phoneField, phoneErrorLabel); ok = false; }
        if (address.length() > 255) { mark(addressArea, addressErrorLabel); ok = false; }
        if (!ok) return;

        Customer c = new Customer();
        c.setCustomerId(editing == null ? null : editing.getCustomerId());
        c.setCustomerName(name);
        c.setPhone(phone.isEmpty() ? null : phone);
        c.setAddress(address.isEmpty() ? null : address);

        saveCustomerButton.setDisable(true);
        Async.runVoid(() -> {
            if (editing == null) AppContext.get().customers.add(c); else AppContext.get().customers.update(c);
        }, () -> {
            saved = true;
            Ui.closeWindow(saveCustomerButton);
        }, err -> {
            saveCustomerButton.setDisable(false);
            Ui.showMessage(formErrorLabel, Ui.message(err));
        });
    }

    private void mark(javafx.scene.control.Control field, Label error) {
        Ui.setInvalid(field, true);
        Ui.show(error, true);
    }

    private void clear(javafx.scene.control.Control field, Label error) {
        Ui.setInvalid(field, false);
        Ui.show(error, false);
        Ui.showMessage(formErrorLabel, null);
    }
}
