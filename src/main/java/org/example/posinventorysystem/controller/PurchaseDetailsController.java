package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.service.LookupService.PurchaseDetail;
import org.example.posinventorysystem.service.LookupService.PurchaseItemView;
import org.example.posinventorysystem.navigation.*;

import java.math.BigDecimal;

/** Read-only view of one purchase (opened from the Purchases list). Call {@link #load(int)} after opening. */
public class PurchaseDetailsController extends PageController {
    @FXML private Button backToPurchasesButton;
    @FXML private Label referenceNumberHeaderLabel, purchaseStatusBadge, referenceNumberValue, purchaseDateValue,
            purchaseStatusValueBadge, purchaseIdValue, supplierNameValue, supplierPhoneValue, supplierAddressValue,
            supplierNoteLabel, createdByNameValue, createdByUserIdValue, itemCountLabel, productLinesValue,
            totalQuantityValue, itemCountSummaryValue, subtotalValue, currencyLabel, grandTotalValue;
    @FXML private TableView<PurchaseItemView> purchaseItemsTable;
    @FXML private TableColumn<PurchaseItemView, String> productNameCol, barcodeCol, quantityCol, unitCostCol, lineTotalCol;

    @FXML
    private void initialize() {
        setupChrome(View.PURCHASE_DETAILS);
        Ui.textColumn(productNameCol, PurchaseItemView::productName);
        Ui.textColumn(barcodeCol, i -> Ui.orDash(i.barcode()));
        Ui.numberColumn(quantityCol, i -> String.valueOf(i.quantity()));
        Ui.numberColumn(unitCostCol, i -> Ui.money(i.unitCost()));
        Ui.numberColumn(lineTotalCol, i -> Ui.money(i.lineTotal()));
        backToPurchasesButton.setOnAction(e -> Navigator.show(View.PURCHASES));
        currencyLabel.setText(AppContext.get().currency());
        Ui.show(supplierNoteLabel, false);
    }

    public void load(int purchaseId) {
        Async.run(() -> AppContext.get().lookup.getPurchaseDetail(purchaseId), this::show);
    }

    private void show(PurchaseDetail d) {
        var p = d.purchase();
        referenceNumberHeaderLabel.setText(p.getReferenceNo());
        referenceNumberValue.setText(p.getReferenceNo());
        purchaseDateValue.setText(Ui.dateTime(p.getPurchaseDate()));
        purchaseIdValue.setText(String.valueOf(p.getPurchaseId()));
        for (Label badge : new Label[]{purchaseStatusBadge, purchaseStatusValueBadge}) {
            badge.setText(Ui.capitalize(p.getStatus()));
            badge.getStyleClass().removeAll("badge-green", "badge-red", "badge-amber", "badge-gray");
            badge.getStyleClass().add(PurchasesController.statusBadge(p.getStatus()));
        }

        if (d.supplier() == null) {
            supplierNameValue.setText("Unknown supplier");
            supplierPhoneValue.setText("-");
            supplierAddressValue.setText("-");
            Ui.show(supplierNoteLabel, true);
        } else {
            supplierNameValue.setText(d.supplier().getSupplierName());
            supplierPhoneValue.setText(Ui.orDash(d.supplier().getPhone()));
            supplierAddressValue.setText(Ui.orDash(d.supplier().getAddress()));
        }
        createdByNameValue.setText(d.createdBy() == null ? "Unknown user" : d.createdBy());
        createdByUserIdValue.setText("User ID: " + p.getUserId());

        purchaseItemsTable.getItems().setAll(d.items());
        int qty = d.items().stream().mapToInt(PurchaseItemView::quantity).sum();
        itemCountLabel.setText(Ui.plural(d.items().size(), "item"));
        productLinesValue.setText(String.valueOf(d.items().size()));
        totalQuantityValue.setText(String.valueOf(qty));
        itemCountSummaryValue.setText(String.valueOf(d.items().size()));
        BigDecimal total = p.getTotal() == null ? BigDecimal.ZERO : p.getTotal();
        subtotalValue.setText(Ui.money(total));
        grandTotalValue.setText(Ui.money(total));
    }
}
