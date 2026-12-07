package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.service.LookupService.PurchaseRow;
import org.example.posinventorysystem.navigation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Purchases page (admin): list of purchases with search, supplier / status / date filters. */
public class PurchasesController extends PageController {
    @FXML private Label purchasesSubtitleLabel, totalPurchasesValue, totalPurchaseAmountValue, completedPurchasesValue,
            cancelledPurchasesValue, purchaseCountLabel, pageInfoLabel;
    @FXML private Button newPurchaseButton, clearFiltersButton, prevPageButton, nextPageButton;
    @FXML private TextField purchaseSearchField;
    @FXML private ComboBox<String> supplierFilterCombo, statusFilterCombo;
    @FXML private DatePicker fromDatePicker, toDatePicker;
    @FXML private TableView<PurchaseRow> purchasesTable;
    @FXML private TableColumn<PurchaseRow, String> referenceNoCol, purchaseDateCol, supplierCol, itemsCol, totalCol;
    @FXML private TableColumn<PurchaseRow, PurchaseRow> statusCol, actionsCol;

    private static final String ALL_SUPPLIERS = "All suppliers";

    private Pager<PurchaseRow> pager;
    private List<PurchaseRow> all = List.of();

    @FXML
    private void initialize() {
        setupChrome(View.PURCHASES);
        pager = new Pager<>(purchasesTable, pageInfoLabel, prevPageButton, nextPageButton, "purchase");

        Ui.textColumn(referenceNoCol, r -> r.purchase().getReferenceNo());
        Ui.textColumn(purchaseDateCol, r -> Ui.dateTime(r.purchase().getPurchaseDate()));
        Ui.textColumn(supplierCol, PurchaseRow::supplierName);
        Ui.numberColumn(itemsCol, r -> String.valueOf(r.itemCount()));
        Ui.numberColumn(totalCol, r -> Ui.moneyC(r.purchase().getTotal()));
        Ui.badgeColumn(statusCol, r -> Ui.capitalize(r.purchase().getStatus()), r -> statusBadge(r.purchase().getStatus()));
        Ui.actionsColumn(actionsCol, r -> List.of(Ui.viewButton(() -> open(r))));

        Ui.fillFilter(statusFilterCombo, "All statuses", List.of("Completed", "Cancelled", "Refunded"));
        Ui.fillFilter(supplierFilterCombo, ALL_SUPPLIERS, List.<String>of());
        statusFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        supplierFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        purchaseSearchField.textProperty().addListener((o, a, b) -> applyFilter());
        fromDatePicker.valueProperty().addListener((o, a, b) -> reload());
        toDatePicker.valueProperty().addListener((o, a, b) -> reload());
        clearFiltersButton.setOnAction(e -> {
            purchaseSearchField.clear();
            statusFilterCombo.getSelectionModel().select(0);
            supplierFilterCombo.getSelectionModel().select(0);
            fromDatePicker.setValue(null);
            toDatePicker.setValue(null);
        });
        newPurchaseButton.setOnAction(e -> Navigator.show(View.NEW_PURCHASE));
        reload();
    }

    static String statusBadge(String status) {
        return switch (status == null ? "" : status) {
            case "completed" -> "badge-green";
            case "cancelled" -> "badge-red";
            case "refunded" -> "badge-amber";
            default -> "badge-gray";
        };
    }

    private void reload() {
        // empty date pickers mean "all time"
        LocalDate from = fromDatePicker.getValue() != null ? fromDatePicker.getValue() : LocalDate.of(2000, 1, 1);
        LocalDate to = toDatePicker.getValue() != null ? toDatePicker.getValue() : LocalDate.now().plusYears(1);
        Async.run(() -> AppContext.get().lookup.getPurchaseRows(from, to), rows -> {
            all = rows.stream().sorted((a, b) -> b.purchase().getPurchaseDate().compareTo(a.purchase().getPurchaseDate())).toList();
            String selected = supplierFilterCombo.getValue();
            List<String> names = all.stream().map(PurchaseRow::supplierName).distinct().sorted().toList();
            Ui.fillFilter(supplierFilterCombo, ALL_SUPPLIERS, names);
            if (selected != null && names.contains(selected)) supplierFilterCombo.setValue(selected);

            BigDecimal completed = all.stream().filter(r -> "completed".equals(r.purchase().getStatus()))
                    .map(r -> r.purchase().getTotal()).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalPurchasesValue.setText(String.valueOf(all.size()));
            totalPurchaseAmountValue.setText(Ui.money(completed));
            completedPurchasesValue.setText(String.valueOf(all.stream().filter(r -> "completed".equals(r.purchase().getStatus())).count()));
            cancelledPurchasesValue.setText(String.valueOf(all.stream().filter(r -> "cancelled".equals(r.purchase().getStatus())).count()));
            purchasesSubtitleLabel.setText("Stock purchased from your suppliers");
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = purchaseSearchField.getText() == null ? "" : purchaseSearchField.getText().trim().toLowerCase();
        String supplier = supplierFilterCombo.getValue();
        String status = statusFilterCombo.getValue();
        List<PurchaseRow> shown = all.stream()
                .filter(r -> t.isEmpty() || r.purchase().getReferenceNo().toLowerCase().contains(t)
                        || r.supplierName().toLowerCase().contains(t))
                .filter(r -> supplier == null || ALL_SUPPLIERS.equals(supplier) || supplier.equals(r.supplierName()))
                .filter(r -> status == null || status.startsWith("All ") || status.equalsIgnoreCase(r.purchase().getStatus()))
                .toList();
        pager.setItems(shown);
        purchaseCountLabel.setText(Ui.plural(shown.size(), "purchase"));
    }

    private void open(PurchaseRow r) {
        Navigator.<PurchaseDetailsController>show(View.PURCHASE_DETAILS, c -> c.load(r.purchase().getPurchaseId()));
    }
}
