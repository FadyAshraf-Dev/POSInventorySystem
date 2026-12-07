package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

/** Add / Edit category dialog. */
public class CategoryFormController {
    @FXML private Label formTitleLabel, formErrorLabel;
    @FXML private Button closeFormButton, cancelCategoryButton, saveCategoryButton;
    @FXML private TextField categoryNameField;

    private Category editing;
    private boolean saved;

    @FXML
    private void initialize() {
        closeFormButton.setOnAction(e -> Ui.closeWindow(saveCategoryButton));
        cancelCategoryButton.setOnAction(e -> Ui.closeWindow(saveCategoryButton));
        saveCategoryButton.setOnAction(e -> save());
        categoryNameField.setOnAction(e -> save());
        categoryNameField.textProperty().addListener((o, a, b) -> Ui.showMessage(formErrorLabel, null));
    }

    /** null = add a new category. */
    public void setCategory(Category category) {
        this.editing = category;
        formTitleLabel.setText(category == null ? "Add Category" : "Edit Category");
        if (category != null) categoryNameField.setText(category.getCategoryName());
    }

    public boolean isSaved() {
        return saved;
    }

    private void save() {
        Category c = new Category(editing == null ? null : editing.getCategoryId(), categoryNameField.getText());
        saveCategoryButton.setDisable(true);
        Async.runVoid(() -> {
            if (editing == null) AppContext.get().categories.add(c); else AppContext.get().categories.update(c);
        }, () -> {
            saved = true;
            Ui.closeWindow(saveCategoryButton);
        }, err -> {
            saveCategoryButton.setDisable(false);
            Ui.showMessage(formErrorLabel, Ui.message(err));
        });
    }
}
