package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.model.Unit;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

/** Add / Edit unit dialog. */
public class UnitFormController {
    @FXML private Label formTitleLabel, formErrorLabel;
    @FXML private Button closeFormButton, cancelUnitButton, saveUnitButton;
    @FXML private TextField unitNameField;

    private Unit editing;
    private boolean saved;

    @FXML
    private void initialize() {
        closeFormButton.setOnAction(e -> Ui.closeWindow(saveUnitButton));
        cancelUnitButton.setOnAction(e -> Ui.closeWindow(saveUnitButton));
        saveUnitButton.setOnAction(e -> save());
        unitNameField.setOnAction(e -> save());
        unitNameField.textProperty().addListener((o, a, b) -> Ui.showMessage(formErrorLabel, null));
    }

    /** null = add a new unit. */
    public void setUnit(Unit unit) {
        this.editing = unit;
        formTitleLabel.setText(unit == null ? "Add Unit" : "Edit Unit");
        if (unit != null) unitNameField.setText(unit.getUnitName());
    }

    public boolean isSaved() {
        return saved;
    }

    private void save() {
        Unit u = new Unit();
        u.setUnitId(editing == null ? null : editing.getUnitId());
        u.setUnitName(unitNameField.getText());
        saveUnitButton.setDisable(true);
        Async.runVoid(() -> {
            if (editing == null) AppContext.get().units.add(u); else AppContext.get().units.update(u);
        }, () -> {
            saved = true;
            Ui.closeWindow(saveUnitButton);
        }, err -> {
            saveUnitButton.setDisable(false);
            Ui.showMessage(formErrorLabel, Ui.message(err));
        });
    }
}
