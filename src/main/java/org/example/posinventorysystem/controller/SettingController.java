package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Setting;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Store settings (admin): name, contact details, currency and tax rate. */
public class SettingController extends PageController {
    private static final List<String> CURRENCIES = List.of("EGP", "USD", "EUR", "GBP", "SAR", "AED", "KWD", "QAR");

    @FXML private TextField storeNameField, storeEmailField, storePhoneField, storeAddressField, taxRateField;
    @FXML private ComboBox<String> currencyCombo;
    @FXML private Label settingsMessageLabel;
    @FXML private Button resetSettingsButton, saveSettingsButton;

    private Setting loaded;

    @FXML
    private void initialize() {
        setupChrome(View.SETTINGS);
        currencyCombo.getItems().setAll(CURRENCIES);
        resetSettingsButton.setOnAction(e -> fill(loaded));
        saveSettingsButton.setOnAction(e -> save());
        load();
    }

    private void load() {
        Async.run(() -> AppContext.get().settings.get(), s -> {
            loaded = s;
            fill(s);
        });
    }

    private void fill(Setting s) {
        Ui.showMessage(settingsMessageLabel, null);
        if (s == null) return;
        storeNameField.setText(s.getStoreName());
        storeEmailField.setText(s.getStoreEmail() == null ? "" : s.getStoreEmail());
        storePhoneField.setText(s.getStorePhone() == null ? "" : s.getStorePhone());
        storeAddressField.setText(s.getStoreAddress() == null ? "" : s.getStoreAddress());
        if (s.getCurrency() != null && !currencyCombo.getItems().contains(s.getCurrency())) {
            List<String> items = new ArrayList<>(CURRENCIES);
            items.add(0, s.getCurrency());
            currencyCombo.getItems().setAll(items);
        }
        currencyCombo.setValue(s.getCurrency());
        taxRateField.setText(s.getTaxRate() == null ? "0" : s.getTaxRate().toPlainString());
    }

    private void save() {
        Setting s = new Setting();
        try {
            s.setSettingId(loaded == null ? null : loaded.getSettingId());
            s.setStoreName(storeNameField.getText() == null ? "" : storeNameField.getText().trim());
            s.setStoreEmail(blankToNull(storeEmailField.getText()));
            s.setStorePhone(blankToNull(storePhoneField.getText()));
            s.setStoreAddress(blankToNull(storeAddressField.getText()));
            s.setCurrency(currencyCombo.getValue());
            BigDecimal tax = Ui.parseMoney(taxRateField.getText(), "Tax rate");
            s.setTaxRate(tax);
        } catch (IllegalArgumentException ex) {
            Ui.showMessage(settingsMessageLabel, ex.getMessage());
            return;
        }
        saveSettingsButton.setDisable(true);
        Async.runVoid(() -> {
            AppContext.get().settings.save(s);
            AppContext.get().reloadSettings();
        }, () -> {
            saveSettingsButton.setDisable(false);
            loaded = s;
            Ui.info("Settings", "Settings saved.");
        }, err -> {
            saveSettingsButton.setDisable(false);
            Ui.showMessage(settingsMessageLabel, Ui.message(err));
        });
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
