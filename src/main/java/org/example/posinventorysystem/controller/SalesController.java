package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.User;
import org.example.posinventorysystem.service.CurrentUser;
import org.example.posinventorysystem.service.LookupService.SaleRow;
import org.example.posinventorysystem.navigation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Sales history. The administrator sees every invoice (and can filter by cashier); a cashier sees his own.
 * Row actions: view the invoice, return some items, refund the whole invoice.
 */
public class SalesController extends PageController {
    private static final User ALL_CASHIERS = new User();
    static {
        ALL_CASHIERS.setFullName("All cashiers");
    }

    @FXML private Label salesSubtitleLabel, totalInvoicesValue, completedInvoicesValue, completedRevenueValue,
            heldInvoicesValue, saleCountLabel, pageInfoLabel;
    @FXML private Button newSaleButton, clearFiltersButton, prevPageButton, nextPageButton;
    @FXML private TextField saleSearchField;
    @FXML private ComboBox<String> statusFilterCombo, paymentFilterCombo;
    @FXML private ComboBox<User> cashierFilterCombo;
    @FXML private DatePicker fromDatePicker, toDatePicker;
    @FXML private TableView<SaleRow> salesTable;
    @FXML private TableColumn<SaleRow, String> invoiceNoCol, saleDateCol, customerCol, cashierCol, paymentCol, totalCol;
    @FXML private TableColumn<SaleRow, SaleRow> statusCol, actionsCol;

    private Pager<SaleRow> pager;
    private List<SaleRow> all = List.of();
    private long reloadVersion;

    @FXML
    private void initialize() {
        setupChrome(View.SALES);
        pager = new Pager<>(salesTable, pageInfoLabel, prevPageButton, nextPageButton, "invoice");

        Ui.textColumn(invoiceNoCol, r -> r.sale().getInvoiceNo());
        Ui.textColumn(saleDateCol, r -> Ui.dateTime(r.sale().getSaleDate()));
        Ui.textColumn(customerCol, SaleRow::customerName);
        Ui.textColumn(cashierCol, SaleRow::cashierName);
        Ui.textColumn(paymentCol, r -> paymentText(r.payments()));
        Ui.numberColumn(totalCol, r -> Ui.moneyC(r.sale().getTotal()));
        Ui.badgeColumn(statusCol, r -> Ui.capitalize(r.sale().getStatus()), r -> statusBadge(r.sale().getStatus()));
        Ui.actionsColumn(actionsCol, r -> {
            List<Node> buttons = new ArrayList<>();
            buttons.add(Ui.viewButton(() -> open(r)));
            if ("completed".equals(r.sale().getStatus())) {
                buttons.add(Ui.iconButton(Ui.ICON_RETURN, "icon-gray", "Return items", () -> returnItems(r)));
                buttons.add(Ui.iconButton(Ui.ICON_REFUND, "icon-red", "Refund the whole invoice", () -> refund(r)));
            }
            return buttons;
        });
        salesTable.setRowFactory(tv -> {
            TableRow<SaleRow> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) open(row.getItem()); });
            return row;
        });

        Ui.fillFilter(statusFilterCombo, "All statuses", List.of("Completed", "Held", "Refunded", "Cancelled"));
        Ui.fillFilter(paymentFilterCombo, "All payment methods", List.of("Cash", "Card", "Mobile", "Other"));
        cashierFilterCombo.setConverter(Ui.converter(User::getFullName));
        Ui.fillFilter(cashierFilterCombo, ALL_CASHIERS, List.<User>of());
        // the cashier filter only makes sense for the administrator
        Ui.show(cashierFilterCombo, CurrentUser.isAdmin());

        statusFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        paymentFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        cashierFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        saleSearchField.textProperty().addListener((o, a, b) -> applyFilter());
        fromDatePicker.valueProperty().addListener((o, a, b) -> reload());
        toDatePicker.valueProperty().addListener((o, a, b) -> reload());
        clearFiltersButton.setOnAction(e -> {
            saleSearchField.clear();
            statusFilterCombo.getSelectionModel().select(0);
            paymentFilterCombo.getSelectionModel().select(0);
            cashierFilterCombo.getSelectionModel().select(0);
            fromDatePicker.setValue(null);
            toDatePicker.setValue(null);
        });
        newSaleButton.setOnAction(e -> Navigator.show(View.NEW_SALE));

        if (CurrentUser.isAdmin()) {
            Async.run(() -> AppContext.get().users.getAll(), users -> {
                User selected = cashierFilterCombo.getValue();
                Ui.fillFilter(cashierFilterCombo, ALL_CASHIERS, users);
                if (selected != null && selected.getUserId() != null) {
                    users.stream().filter(u -> u.getUserId().equals(selected.getUserId())).findFirst()
                            .ifPresent(u -> cashierFilterCombo.getSelectionModel().select(u));
                }
            }, err -> { });
        }
        reload();
    }

    /** Pre-fills the search box (used by the global search in the top bar). */
    public void setSearch(String term) {
        saleSearchField.setText(term);
    }

    static String statusBadge(String status) {
        return switch (status == null ? "" : status) {
            case "completed" -> "badge-green";
            case "held" -> "badge-amber";
            case "refunded" -> "badge-gray";
            case "cancelled" -> "badge-red";
            default -> "badge-gray";
        };
    }

    private static String paymentText(String payments) {
        if (payments == null || payments.isBlank()) return "-";
        List<String> parts = new ArrayList<>();
        for (String p : payments.split(" \\+ ")) parts.add(Ui.capitalize(p));
        return String.join(" + ", parts);
    }

    private void reload() {
        long requestVersion = ++reloadVersion;
        LocalDate selectedFrom = fromDatePicker.getValue();
        LocalDate selectedTo = toDatePicker.getValue();
        if (selectedFrom != null && selectedTo != null && selectedFrom.isAfter(selectedTo)) {
            all = List.of();
            pager.setItems(all);
            totalInvoicesValue.setText("0");
            completedInvoicesValue.setText("0");
            heldInvoicesValue.setText("0");
            completedRevenueValue.setText(Ui.money(BigDecimal.ZERO));
            saleCountLabel.setText(Ui.plural(0, "invoice"));
            salesSubtitleLabel.setText("Start date must be on or before end date.");
            return;
        }
        LocalDate from = selectedFrom != null ? selectedFrom : LocalDate.of(2000, 1, 1);
        LocalDate to = selectedTo != null ? selectedTo : LocalDate.now().plusYears(1);
        Async.run(() -> AppContext.get().lookup.getSaleRows(from, to), rows -> {
            if (requestVersion != reloadVersion) return;
            all = rows.stream().sorted((a, b) -> b.sale().getSaleDate().compareTo(a.sale().getSaleDate())).toList();
            salesSubtitleLabel.setText(CurrentUser.isAdmin() ? "All invoices of the store" : "Your invoices");
            totalInvoicesValue.setText(String.valueOf(all.size()));
            completedInvoicesValue.setText(String.valueOf(count("completed")));
            heldInvoicesValue.setText(String.valueOf(count("held")));
            BigDecimal revenue = all.stream().filter(r -> "completed".equals(r.sale().getStatus()))
                    .map(r -> r.sale().getTotal()).reduce(BigDecimal.ZERO, BigDecimal::add);
            completedRevenueValue.setText(Ui.money(revenue));
            applyFilter();
        });
    }

    private long count(String status) {
        return all.stream().filter(r -> status.equals(r.sale().getStatus())).count();
    }

    private void applyFilter() {
        String t = saleSearchField.getText() == null ? "" : saleSearchField.getText().trim().toLowerCase();
        String status = statusFilterCombo.getValue();
        String payment = paymentFilterCombo.getValue();
        User cashier = cashierFilterCombo.getValue();
        List<SaleRow> shown = all.stream()
                .filter(r -> t.isEmpty() || r.sale().getInvoiceNo().toLowerCase().contains(t)
                        || r.customerName().toLowerCase().contains(t))
                .filter(r -> status == null || status.startsWith("All ") || status.equalsIgnoreCase(r.sale().getStatus()))
                .filter(r -> payment == null || payment.startsWith("All ") || r.payments().contains(payment.toLowerCase()))
                .filter(r -> cashier == null || cashier.getUserId() == null || cashier.getUserId().equals(r.sale().getUserId()))
                .toList();
        pager.setItems(shown);
        saleCountLabel.setText(Ui.plural(shown.size(), "invoice"));
    }

    private void open(SaleRow r) {
        Navigator.<SaleDetailsController>show(View.SALE_DETAILS, c -> c.load(r.sale().getSaleId()));
    }

    private void returnItems(SaleRow r) {
        ReturnDialog.open(r.sale().getSaleId(), r.sale().getInvoiceNo(), this::reload);
    }

    private void refund(SaleRow r) {
        if (!Ui.confirm("Refund invoice", "Refund everything of " + r.sale().getInvoiceNo()
                + " and put the products back in stock?")) return;
        Ui.prompt("Refund " + r.sale().getInvoiceNo(), "Reason for the refund", "Reason:").ifPresent(reason ->
                Async.runVoid(() -> AppContext.get().returns.refund(r.sale().getSaleId(), reason), this::reload));
    }
}
