package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.app.Navigator;
import org.example.posinventorysystem.app.View;
import org.example.posinventorysystem.model.Supplier;
import org.example.posinventorysystem.ui.*;

import java.util.List;

/** Suppliers page (admin). Status is derived from deleted_at: the service returns only active suppliers. */
public class SuppliersController extends PageController {
    @FXML private Label suppliersSubtitleLabel, totalSuppliersValue, activeSuppliersValue, inactiveSuppliersValue,
            supplierCountLabel, pageInfoLabel;
    @FXML private Button addSupplierButton, clearFiltersButton, prevPageButton, nextPageButton;
    @FXML private TextField supplierSearchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private TableView<Supplier> suppliersTable;
    @FXML private TableColumn<Supplier, String> supplierIdCol, supplierNameCol, phoneCol, addressCol;
    @FXML private TableColumn<Supplier, Supplier> statusCol, actionsCol;

    private Pager<Supplier> pager;
    private List<Supplier> all = List.of();

    @FXML
    private void initialize() {
        setupChrome(View.SUPPLIERS);
        pager = new Pager<>(suppliersTable, pageInfoLabel, prevPageButton, nextPageButton, "supplier");

        Ui.textColumn(supplierIdCol, s -> String.valueOf(s.getSupplierId()));
        Ui.textColumn(supplierNameCol, Supplier::getSupplierName);
        Ui.textColumn(phoneCol, s -> Ui.orDash(s.getPhone()));
        Ui.textColumn(addressCol, s -> Ui.orDash(s.getAddress()));
        Ui.badgeColumn(statusCol, s -> "Active", s -> "badge-green");
        Ui.actionsColumn(actionsCol, s -> List.of(
                Ui.viewButton(() -> openForm(s, FormMode.VIEW)),
                Ui.editButton(() -> openForm(s, FormMode.EDIT)),
                Ui.deleteButton(() -> delete(s))));

        Ui.fillFilter(statusFilterCombo, "All statuses", List.of("Active", "Inactive"));
        statusFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        supplierSearchField.textProperty().addListener((o, a, b) -> applyFilter());
        clearFiltersButton.setOnAction(e -> {
            supplierSearchField.clear();
            statusFilterCombo.getSelectionModel().select(0);
        });
        addSupplierButton.setOnAction(e -> openForm(null, FormMode.ADD));
        reload();
    }

    private void reload() {
        Async.run(() -> AppContext.get().suppliers.search(null), list -> {
            all = list;
            totalSuppliersValue.setText(String.valueOf(list.size()));
            activeSuppliersValue.setText(String.valueOf(list.size()));
            inactiveSuppliersValue.setText("0");
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = supplierSearchField.getText() == null ? "" : supplierSearchField.getText().trim().toLowerCase();
        String status = statusFilterCombo.getValue();
        List<Supplier> shown = all.stream()
                .filter(s -> t.isEmpty()
                        || s.getSupplierName().toLowerCase().contains(t)
                        || (s.getPhone() != null && s.getPhone().toLowerCase().contains(t)))
                .filter(s -> !"Inactive".equals(status))
                .toList();
        pager.setItems(shown);
        supplierCountLabel.setText(Ui.plural(shown.size(), "supplier"));
    }

    private void openForm(Supplier supplier, FormMode mode) {
        SupplierFormController form = Navigator.openDialog(View.SUPPLIER_FORM, Navigator.stage(),
                (SupplierFormController c) -> c.setSupplier(supplier, mode));
        if (form.isSaved()) reload();
    }

    private void delete(Supplier s) {
        if (!Ui.confirm("Delete supplier", "Delete the supplier \"" + s.getSupplierName() + "\"?")) return;
        Async.runVoid(() -> AppContext.get().suppliers.delete(s.getSupplierId()), this::reload);
    }
}
