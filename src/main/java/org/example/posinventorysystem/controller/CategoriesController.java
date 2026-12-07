package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.navigation.*;

import java.util.List;
import java.util.Map;

/** Categories page (admin). Add / edit / delete categories and see how many products each one has. */
public class CategoriesController extends PageController {
    @FXML private Label categoriesSubtitleLabel, categoryCountLabel, pageInfoLabel;
    @FXML private Button addCategoryButton, prevPageButton, nextPageButton;
    @FXML private TextField categorySearchField;
    @FXML private TableView<Category> categoriesTable;
    @FXML private TableColumn<Category, String> categoryIdCol, categoryNameCol, productCountCol;
    @FXML private TableColumn<Category, Category> actionsCol;

    private Pager<Category> pager;
    private List<Category> all = List.of();
    private Map<Integer, Long> counts = Map.of();

    @FXML
    private void initialize() {
        setupChrome(View.CATEGORIES);
        pager = new Pager<>(categoriesTable, pageInfoLabel, prevPageButton, nextPageButton, "category");

        Ui.textColumn(categoryIdCol, c -> String.valueOf(c.getCategoryId()));
        Ui.textColumn(categoryNameCol, Category::getCategoryName);
        Ui.numberColumn(productCountCol, c -> String.valueOf(counts.getOrDefault(c.getCategoryId(), 0L)));
        Ui.actionsColumn(actionsCol, c -> List.of(Ui.editButton(() -> openForm(c)), Ui.deleteButton(() -> delete(c))));

        addCategoryButton.setOnAction(e -> openForm(null));
        categorySearchField.textProperty().addListener((o, a, b) -> applyFilter());
        reload();
    }

    private void reload() {
        record Data(List<Category> categories, Map<Integer, Long> counts) { }
        Async.run(() -> new Data(AppContext.get().categories.getAll(), AppContext.get().lookup.countProductsByCategory()), d -> {
            all = d.categories();
            counts = d.counts();
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = categorySearchField.getText() == null ? "" : categorySearchField.getText().trim().toLowerCase();
        List<Category> shown = all.stream().filter(c -> t.isEmpty() || c.getCategoryName().toLowerCase().contains(t)).toList();
        pager.setItems(shown);
        categoryCountLabel.setText(Ui.plural(shown.size(), "category").replace("categorys", "categories"));
        categoriesSubtitleLabel.setText("Group your products into categories (" + all.size() + " in total)");
    }

    private void openForm(Category category) {
        CategoryFormController form = Navigator.openDialog(View.CATEGORY_FORM, Navigator.stage(),
                (CategoryFormController c) -> c.setCategory(category));
        if (form.isSaved()) reload();
    }

    private void delete(Category c) {
        if (!Ui.confirm("Delete category", "Delete the category \"" + c.getCategoryName() + "\"?")) return;
        Async.runVoid(() -> AppContext.get().categories.delete(c.getCategoryId()), this::reload);
    }
}
