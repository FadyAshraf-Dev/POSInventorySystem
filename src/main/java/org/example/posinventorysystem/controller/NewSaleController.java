package org.example.posinventorysystem.controller;

import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.util.Duration;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Customer;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.service.CurrentUser;
import org.example.posinventorysystem.service.dto.CartLine;
import org.example.posinventorysystem.service.dto.CheckoutRequest;
import org.example.posinventorysystem.service.dto.PaymentLine;
import org.example.posinventorysystem.navigation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * POS screen: find products (search or barcode + Enter), fill the cart, take payments and complete the sale
 * with SaleService.completeSale. Totals are calculated here with the same rule as the service (the service
 * recalculates and validates everything again when the sale is saved).
 */
public class NewSaleController extends PageController {
    private static final class Line {
        final Product product;
        int quantity = 1;
        BigDecimal discount = BigDecimal.ZERO;

        Line(Product product) { this.product = product; }

        BigDecimal gross() { return product.getSellingPrice().multiply(BigDecimal.valueOf(quantity)); }
        BigDecimal total() { return gross().subtract(discount); }
    }

    @FXML private Button backToSalesButton, walkInCustomerButton, addProductButton, payRemainingButton, addPaymentButton,
            holdSaleButton, completeSaleButton;
    @FXML private Label newSaleSubtitleLabel, customerNameValue, customerPhoneValue, orderItemCountLabel,
            invoiceNumberPreviewLabel, cashierNameValue, subtotalValue, taxRateLabel, taxValue, currencyLabel,
            grandTotalValue, totalPaidValue, remainingValue, changeValue, saleErrorLabel, completeSaleHintLabel;
    @FXML private ComboBox<Customer> customerCombo;
    @FXML private ComboBox<String> paymentMethodCombo;
    @FXML private TextField productSearchField, paymentAmountField, invoiceDiscountField;
    @FXML private TableView<Product> productResultsTable;
    @FXML private TableColumn<Product, String> resultProductNameCol, resultBarcodeCol, resultPriceCol;
    @FXML private TableColumn<Product, Product> resultStockCol, resultActionsCol;
    @FXML private TableView<Line> orderItemsTable;
    @FXML private TableColumn<Line, String> itemProductCol, itemBarcodeCol, itemAvailableStockCol, itemQuantityCol,
            itemUnitPriceCol, itemDiscountCol, itemLineTotalCol;
    @FXML private TableColumn<Line, Line> itemActionsCol;
    @FXML private TableView<PaymentLine> paymentEntriesTable;
    @FXML private TableColumn<PaymentLine, String> entryMethodCol, entryAmountCol;
    @FXML private TableColumn<PaymentLine, PaymentLine> entryActionsCol;

    private final ObservableList<Line> lines = FXCollections.observableArrayList();
    private final ObservableList<PaymentLine> payments = FXCollections.observableArrayList();
    private FilteredList<Customer> customerItems;
    private boolean settingCustomer;
    private String displayedProductSearchTerm = "";
    private long productSearchVersion;
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(250));
    private BigDecimal total = BigDecimal.ZERO;

    @FXML
    private void initialize() {
        setupChrome(View.NEW_SALE);
        currencyLabel.setText(AppContext.get().currency());
        cashierNameValue.setText(CurrentUser.isLoggedIn() ? CurrentUser.getUser().getFullName() : "-");
        BigDecimal rate = AppContext.get().taxRate();
        taxRateLabel.setText("Tax (" + rate.stripTrailingZeros().toPlainString() + "%)");
        // The service has no "hold sale" operation, so the button is not offered.
        Ui.show(holdSaleButton, false);
        newInvoiceNumber();

        // --- customer (editable combo) ---
        customerCombo.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Customer c) { return c == null ? "" : c.getCustomerName(); }
            @Override public Customer fromString(String s) {
                if (customerItems == null || s == null || s.isBlank()) return null;
                return customerItems.stream().filter(c -> c.getCustomerName().equalsIgnoreCase(s.trim()))
                        .findFirst().orElse(null);
            }
        });
        customerCombo.getEditor().textProperty().addListener((o, old, text) -> {
            if (settingCustomer || customerItems == null) return;
            Customer sel = customerCombo.getValue();
            if (sel != null && sel.getCustomerName().equalsIgnoreCase(text == null ? "" : text.trim())) return;
            // Typing a different customer must never leave the previous customer's ID selected.
            // Preserve the text because clearing an editable ComboBox value can reset its editor.
            if (sel != null) {
                String editorText = text == null ? "" : text;
                settingCustomer = true;
                customerCombo.setValue(null);
                customerCombo.getEditor().setText(editorText);
                settingCustomer = false;
            }
            String t = text == null ? "" : text.trim().toLowerCase();
            customerItems.setPredicate(c -> t.isEmpty() || c.getCustomerName().toLowerCase().contains(t)
                    || (c.getPhone() != null && c.getPhone().contains(t)));
            if (!customerItems.isEmpty() && customerCombo.getScene() != null) customerCombo.show();
        });
        customerCombo.valueProperty().addListener((o, a, c) -> showCustomer(c));
        walkInCustomerButton.setOnAction(e -> {
            settingCustomer = true;
            customerCombo.setValue(null);
            customerCombo.getEditor().clear();
            settingCustomer = false;
            if (customerItems != null) customerItems.setPredicate(x -> true);
            showCustomer(null);
        });
        showCustomer(null);

        // --- product search ---
        Ui.textColumn(resultProductNameCol, Product::getProductName);
        Ui.textColumn(resultBarcodeCol, p -> Ui.orDash(p.getBarcode()));
        Ui.numberColumn(resultPriceCol, p -> Ui.money(p.getSellingPrice()));
        Ui.badgeColumn(resultStockCol, p -> "out".equals(Ui.stockLevel(p)) ? "Out of stock" : String.valueOf(p.getQuantityInStock()),
                Ui::stockBadge);
        Ui.actionsColumn(resultActionsCol, p -> {
            Button add = Ui.addButton(() -> addProduct(p));
            add.setDisable(p.getQuantityInStock() <= 0);
            return List.of(add);
        });
        searchDelay.setOnFinished(e -> search());
        productSearchField.textProperty().addListener((o, a, b) -> {
            productResultsTable.getSelectionModel().clearSelection();
            searchDelay.playFromStart();
        });
        productSearchField.setOnAction(e -> scan());
        addProductButton.setOnAction(e -> addSelectedProduct());
        productResultsTable.setRowFactory(tv -> {
            TableRow<Product> row = new TableRow<>();
            row.setOnMouseClicked(e -> { if (e.getClickCount() == 2 && !row.isEmpty()) addProduct(row.getItem()); });
            return row;
        });

        // --- cart ---
        orderItemsTable.setItems(lines);
        Ui.textColumn(itemProductCol, l -> l.product.getProductName());
        Ui.textColumn(itemBarcodeCol, l -> Ui.orDash(l.product.getBarcode()));
        Ui.numberColumn(itemAvailableStockCol, l -> String.valueOf(l.product.getQuantityInStock()));
        Ui.inputColumn(itemQuantityCol, l -> String.valueOf(l.quantity), (l, text) -> {
            try {
                int q = Ui.parseInt(text, "Quantity");
                if (q <= 0) throw new IllegalArgumentException("Quantity must be greater than zero.");
                if (q > l.product.getQuantityInStock()) {
                    throw new IllegalArgumentException("Only " + l.product.getQuantityInStock() + " of "
                            + l.product.getProductName() + " in stock.");
                }
                l.quantity = q;
                if (l.discount.compareTo(l.gross()) > 0) l.discount = BigDecimal.ZERO;
                Ui.showMessage(saleErrorLabel, null);
            } catch (IllegalArgumentException ex) {
                Ui.showMessage(saleErrorLabel, ex.getMessage());
            }
            recalc();
        });
        Ui.numberColumn(itemUnitPriceCol, l -> Ui.money(l.product.getSellingPrice()));
        Ui.inputColumn(itemDiscountCol, l -> l.discount.toPlainString(), (l, text) -> {
            try {
                BigDecimal d = Ui.parseMoney(text, "Discount");
                if (d.signum() < 0 || d.compareTo(l.gross()) > 0) {
                    throw new IllegalArgumentException("Discount must be between 0 and the line amount.");
                }
                l.discount = d;
                Ui.showMessage(saleErrorLabel, null);
            } catch (IllegalArgumentException ex) {
                Ui.showMessage(saleErrorLabel, ex.getMessage());
            }
            recalc();
        });
        Ui.numberColumn(itemLineTotalCol, l -> Ui.money(l.total()));
        Ui.actionsColumn(itemActionsCol, l -> List.of(Ui.deleteButton(() -> { lines.remove(l); recalc(); })));
        invoiceDiscountField.textProperty().addListener((o, a, b) -> recalc());

        // --- payments ---
        Ui.fillFilter(paymentMethodCombo, "Cash", List.of("Card", "Mobile", "Other"));
        paymentEntriesTable.setItems(payments);
        Ui.textColumn(entryMethodCol, p -> Ui.capitalize(p.method()));
        Ui.numberColumn(entryAmountCol, p -> Ui.money(p.amount()));
        Ui.actionsColumn(entryActionsCol, p -> List.of(Ui.deleteButton(() -> { payments.remove(p); recalc(); })));
        payRemainingButton.setOnAction(e -> paymentAmountField.setText(remaining().toPlainString()));
        addPaymentButton.setOnAction(e -> addPayment());
        paymentAmountField.setOnAction(e -> addPayment());

        backToSalesButton.setOnAction(e -> Navigator.show(View.SALES));
        completeSaleButton.setOnAction(e -> complete());

        Async.run(() -> AppContext.get().customers.search(null), list -> {
            customerItems = new FilteredList<>(FXCollections.observableArrayList(list), c -> true);
            customerCombo.setItems(customerItems);
        }, err -> { });
        search();
        recalc();
    }

    /** Pre-fills the product search (used by the global search in the top bar). */
    public void setProductSearch(String term) {
        productSearchField.setText(term);
    }

    private void newInvoiceNumber() {
        invoiceNumberPreviewLabel.setText("...");
        Async.run(() -> AppContext.get().sales.generateInvoiceNo(), invoiceNumberPreviewLabel::setText,
                err -> invoiceNumberPreviewLabel.setText("-"));
    }

    private void showCustomer(Customer c) {
        customerNameValue.setText(c == null ? "Walk-in Customer" : c.getCustomerName());
        customerPhoneValue.setText(c == null ? "-" : Ui.orDash(c.getPhone()));
    }

    // ---- products -------------------------------------------------------------------------------

    private void search() {
        String term = productSearchField.getText() == null ? "" : productSearchField.getText().trim();
        long requestVersion = ++productSearchVersion;
        Async.run(() -> AppContext.get().products.search(term), list -> {
            // The search box or an explicit barcode scan may have superseded this request.
            String now = productSearchField.getText() == null ? "" : productSearchField.getText().trim();
            if (requestVersion != productSearchVersion || !now.equals(term)) return;
            productResultsTable.setItems(FXCollections.observableArrayList(
                    list.stream().filter(Product::isActive).limit(60).toList()));
            displayedProductSearchTerm = term;
        }, err -> { });
    }

    /**
     * "Add Product" button: adds the selected result row. With no selection it falls back to the only result,
     * or to the first in-stock match of what was typed, and otherwise tells the cashier what to do.
     */
    private void addSelectedProduct() {
        Product p = productResultsTable.getSelectionModel().getSelectedItem();
        if (p == null) {
            List<Product> results = productResultsTable.getItems();
            String typed = productSearchField.getText() == null ? "" : productSearchField.getText().trim();
            if (!typed.isEmpty() && typed.equalsIgnoreCase(displayedProductSearchTerm)) {
                p = results.stream().filter(x -> x.getQuantityInStock() > 0).findFirst().orElse(null);
            }
        }
        if (p == null) {
            Ui.info("Add Product", "Select a product from the list first (or type a name or barcode), then click Add Product.");
            return;
        }
        addProduct(p);
    }

    /** Enter in the search box: a barcode scanner types the code and presses Enter. */
    private void scan() {
        String code = productSearchField.getText() == null ? "" : productSearchField.getText().trim();
        if (code.isEmpty()) return;
        searchDelay.stop();
        productSearchVersion++; // invalidate any name-search request that is still in flight
        displayedProductSearchTerm = "";
        productResultsTable.getSelectionModel().clearSelection();
        productResultsTable.getItems().clear();
        Async.run(() -> AppContext.get().products.getByBarcode(code), found -> {
            // Ignore a late response if the cashier has already entered another code.
            String current = productSearchField.getText() == null ? "" : productSearchField.getText().trim();
            if (!current.equals(code)) return;
            if (found.isPresent() && found.get().isActive()) {
                addProduct(found.get());
                productSearchField.clear();
            } else {
                // Never fall back to the table: it may still contain results from an older search.
                Ui.showMessage(saleErrorLabel, "No product with the barcode " + code + ".");
            }
        }, err -> {
            String current = productSearchField.getText() == null ? "" : productSearchField.getText().trim();
            if (current.equals(code)) Ui.showMessage(saleErrorLabel, Ui.message(err));
        });
    }

    private void addProduct(Product p) {
        Ui.showMessage(saleErrorLabel, null);
        if (p.getQuantityInStock() <= 0) {
            Ui.showMessage(saleErrorLabel, p.getProductName() + " is out of stock.");
            return;
        }
        for (Line l : lines) {
            if (l.product.getProductId().equals(p.getProductId())) {
                if (l.quantity + 1 > p.getQuantityInStock()) {
                    Ui.showMessage(saleErrorLabel, "Only " + p.getQuantityInStock() + " of " + p.getProductName() + " in stock.");
                    return;
                }
                l.quantity++;
                recalc();
                return;
            }
        }
        lines.add(new Line(p));
        recalc();
    }

    // ---- totals ---------------------------------------------------------------------------------

    private BigDecimal subtotal() {
        return lines.stream().map(Line::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal invoiceDiscount() {
        try {
            return Ui.parseMoney(invoiceDiscountField.getText(), "Invoice discount");
        } catch (IllegalArgumentException e) {
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal paid() {
        return payments.stream().map(PaymentLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal remaining() {
        return total.subtract(paid()).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    private void recalc() {
        orderItemsTable.refresh();
        BigDecimal sub = subtotal();
        BigDecimal disc = invoiceDiscount().min(sub).max(BigDecimal.ZERO);
        BigDecimal tax = sub.subtract(disc).multiply(AppContext.get().taxRate())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        total = sub.subtract(disc).add(tax).setScale(2, RoundingMode.HALF_UP);

        orderItemCountLabel.setText(Ui.plural(lines.size(), "item"));
        subtotalValue.setText(Ui.money(sub));
        taxValue.setText(Ui.money(tax));
        grandTotalValue.setText(Ui.money(total));
        totalPaidValue.setText(Ui.money(paid()));
        remainingValue.setText(Ui.money(remaining()));
        changeValue.setText(Ui.money(paid().subtract(total).max(BigDecimal.ZERO)));

        boolean ready = !lines.isEmpty() && paid().compareTo(total) >= 0;
        completeSaleButton.setDisable(!ready);
        completeSaleHintLabel.setText(lines.isEmpty() ? "Add at least one product."
                : paid().compareTo(total) < 0 ? "Add payments that cover the total." : "Ready to complete.");
    }

    private void addPayment() {
        try {
            BigDecimal amount = Ui.parseMoney(paymentAmountField.getText(), "Payment amount");
            if (amount.signum() <= 0) throw new IllegalArgumentException("Enter a payment amount greater than zero.");
            String method = paymentMethodCombo.getValue() == null ? "Cash" : paymentMethodCombo.getValue();
            payments.add(new PaymentLine(method.toLowerCase(), amount));
            paymentAmountField.clear();
            Ui.showMessage(saleErrorLabel, null);
            recalc();
        } catch (IllegalArgumentException ex) {
            Ui.showMessage(saleErrorLabel, ex.getMessage());
        }
    }

    // ---- checkout -------------------------------------------------------------------------------

    private void complete() {
        BigDecimal invDiscount;
        try {
            invDiscount = Ui.parseMoney(invoiceDiscountField.getText(), "Invoice discount");
        } catch (IllegalArgumentException ex) {
            Ui.showMessage(saleErrorLabel, ex.getMessage());
            return;
        }
        Customer customer = customerCombo.getValue();
        CheckoutRequest req = new CheckoutRequest(customer == null ? null : customer.getCustomerId(), invDiscount,
                lines.stream().map(l -> new CartLine(l.product.getProductId(), l.quantity, l.discount)).toList(),
                List.copyOf(payments));

        completeSaleButton.setDisable(true);
        Async.run(() -> AppContext.get().sales.completeSale(req), receipt -> {
            ReceiptDialog.show(receipt);
            resetSale();
        }, err -> {
            Ui.showMessage(saleErrorLabel, Ui.message(err));
            recalc();
        });
    }

    private void resetSale() {
        lines.clear();
        payments.clear();
        invoiceDiscountField.clear();
        paymentAmountField.clear();
        Ui.showMessage(saleErrorLabel, null);
        newInvoiceNumber();
        search();          // refresh stock numbers
        recalc();
    }
}