package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Payment;
import org.example.posinventorysystem.model.Sale;
import org.example.posinventorysystem.service.LookupService.SaleDetail;
import org.example.posinventorysystem.service.LookupService.SaleItemView;
import org.example.posinventorysystem.navigation.*;

import java.math.BigDecimal;

/** Read-only invoice page (opened from Sales History). Call {@link #load(int)} after opening. */
public class SaleDetailsController extends PageController {
    @FXML private Button backToSalesButton;
    @FXML private Label invoiceNumberHeaderLabel, saleStatusBadge, invoiceNumberValue, saleDateValue, invoiceStatusBadge,
            customerNameValue, customerPhoneValue, customerAddressValue, customerNoteLabel, cashierNameValue,
            itemCountLabel, paymentCountLabel, subtotalValue, discountValue, taxValue, grandTotalValue;
    @FXML private TableView<SaleItemView> saleItemsTable;
    @FXML private TableColumn<SaleItemView, String> productNameCol, barcodeCol, quantityCol, unitPriceCol,
            itemDiscountCol, itemSubtotalCol, itemTotalCol;
    @FXML private TableView<Payment> paymentsTable;
    @FXML private TableColumn<Payment, String> paymentMethodCol, paymentAmountCol, paymentDateCol;

    @FXML
    private void initialize() {
        setupChrome(View.SALE_DETAILS);
        Ui.textColumn(productNameCol, SaleItemView::productName);
        Ui.textColumn(barcodeCol, i -> Ui.orDash(i.barcode()));
        Ui.numberColumn(quantityCol, i -> String.valueOf(i.quantity()));
        Ui.numberColumn(unitPriceCol, i -> Ui.money(i.unitPrice()));
        Ui.numberColumn(itemDiscountCol, i -> Ui.money(i.discount()));
        Ui.numberColumn(itemSubtotalCol, i -> Ui.money(i.unitPrice().multiply(BigDecimal.valueOf(i.quantity()))));
        Ui.numberColumn(itemTotalCol, i -> Ui.money(i.lineTotal()));
        Ui.textColumn(paymentMethodCol, p -> Ui.capitalize(p.getMethod()));
        Ui.numberColumn(paymentAmountCol, p -> Ui.moneyC(p.getAmount()));
        Ui.textColumn(paymentDateCol, p -> Ui.dateTime(p.getPaymentDate()));
        backToSalesButton.setOnAction(e -> Navigator.show(View.SALES));
        Ui.show(customerNoteLabel, false);
    }

    public void load(int saleId) {
        Async.run(() -> AppContext.get().lookup.getSaleDetail(saleId), this::show);
    }

    private void show(SaleDetail d) {
        Sale s = d.sale();
        invoiceNumberHeaderLabel.setText(s.getInvoiceNo());
        invoiceNumberValue.setText(s.getInvoiceNo());
        saleDateValue.setText(Ui.dateTime(s.getSaleDate()));
        for (Label badge : new Label[]{saleStatusBadge, invoiceStatusBadge}) {
            badge.setText(Ui.capitalize(s.getStatus()));
            badge.getStyleClass().removeAll("badge-green", "badge-red", "badge-amber", "badge-gray");
            badge.getStyleClass().add(SalesController.statusBadge(s.getStatus()));
        }
        cashierNameValue.setText(d.cashierName());

        switch (d.customerState()) {
            case "FOUND" -> {
                customerNameValue.setText(d.customer().getCustomerName());
                customerPhoneValue.setText(Ui.orDash(d.customer().getPhone()));
                customerAddressValue.setText(Ui.orDash(d.customer().getAddress()));
            }
            case "UNKNOWN" -> {
                customerNameValue.setText("Unknown customer");
                customerPhoneValue.setText("-");
                customerAddressValue.setText("-");
            }
            default -> {
                customerNameValue.setText("Walk-in Customer");
                customerPhoneValue.setText("-");
                customerAddressValue.setText("-");
                Ui.show(customerNoteLabel, true);
            }
        }

        saleItemsTable.getItems().setAll(d.items());
        paymentsTable.getItems().setAll(d.payments());
        itemCountLabel.setText(Ui.plural(d.items().size(), "item"));
        paymentCountLabel.setText(Ui.plural(d.payments().size(), "payment"));
        subtotalValue.setText(Ui.moneyC(s.getSubtotal()));
        discountValue.setText(Ui.moneyC(s.getDiscount()));
        taxValue.setText(Ui.moneyC(s.getTax()));
        grandTotalValue.setText(Ui.moneyC(s.getTotal()));
    }
}
