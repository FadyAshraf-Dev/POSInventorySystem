package org.example.posinventorysystem.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.User;
import org.example.posinventorysystem.repo.ReportRepository.*;
import org.example.posinventorysystem.service.ReportService;
import org.example.posinventorysystem.service.dto.SaleReportRow;
import org.example.posinventorysystem.service.dto.SalesFilter;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Reports (admin): totals, profit, charts, top products, inventory value and the filtered sales report. */
public class ReportsController extends PageController {
    private static final User ALL_CASHIERS = new User();
    static {
        ALL_CASHIERS.setFullName("All cashiers");
    }

    @FXML private DatePicker fromDatePicker, toDatePicker;
    @FXML private Button applyDateFilterButton, viewOutOfStockButton, clearReportFiltersButton;
    @FXML private Label totalSalesValue, revenueValue, costValue, grossProfitValue, inventoryValueLabel,
            outOfStockCountLabel, salesReportCountLabel;
    @FXML private LineChart<String, Number> salesTrendChart;
    @FXML private PieChart paymentMethodChart;
    @FXML private BarChart<String, Number> salesByCategoryChart, salesByCashierChart;
    @FXML private TableView<TopSellingProduct> topProductsTable;
    @FXML private TableColumn<TopSellingProduct, String> topProductNameCol, topProductQtyCol, topProductRevenueCol, topProductProfitCol;
    @FXML private ComboBox<User> cashierFilterCombo;
    @FXML private ComboBox<String> paymentMethodFilterCombo, saleStatusFilterCombo;
    @FXML private TableView<SaleReportRow> salesReportTable;
    @FXML private TableColumn<SaleReportRow, String> invoiceNoCol, saleDateCol, saleCashierCol, saleCustomerCol,
            saleTotalCol, saleStatusCol, salePaymentCol;

    private List<String> outOfStockNames = List.of();
    private long reportLoadVersion;
    private long salesTableLoadVersion;

    @FXML
    private void initialize() {
        setupChrome(View.REPORTS);
        LocalDate today = LocalDate.now();
        fromDatePicker.setValue(today.minusDays(29));   // last 30 days
        toDatePicker.setValue(today);

        Ui.textColumn(topProductNameCol, TopSellingProduct::name);
        Ui.numberColumn(topProductQtyCol, p -> String.valueOf(p.qtySold()));
        Ui.numberColumn(topProductRevenueCol, p -> Ui.money(p.revenue()));
        Ui.numberColumn(topProductProfitCol, p -> Ui.money(p.profit()));

        Ui.textColumn(invoiceNoCol, SaleReportRow::invoiceNo);
        Ui.textColumn(saleDateCol, r -> Ui.dateTime(r.date()));
        Ui.textColumn(saleCashierCol, SaleReportRow::cashierName);
        Ui.textColumn(saleCustomerCol, SaleReportRow::customerName);
        Ui.numberColumn(saleTotalCol, r -> Ui.money(r.total()));
        Ui.textColumn(saleStatusCol, r -> Ui.capitalize(r.status()));
        Ui.textColumn(salePaymentCol, r -> r.paymentMethods() == null ? "-" : r.paymentMethods());

        cashierFilterCombo.setConverter(Ui.converter(User::getFullName));
        Ui.fillFilter(cashierFilterCombo, ALL_CASHIERS, List.<User>of());
        Ui.fillFilter(paymentMethodFilterCombo, "All payment methods", List.of("Cash", "Card", "Mobile", "Other"));
        Ui.fillFilter(saleStatusFilterCombo, "All statuses", List.of("Completed", "Held", "Refunded", "Cancelled"));
        saleStatusFilterCombo.getSelectionModel().select("Completed");
        Async.run(() -> AppContext.get().users.getAll(), users -> Ui.fillFilter(cashierFilterCombo, ALL_CASHIERS, users), e -> { });

        applyDateFilterButton.setOnAction(e -> loadAll());
        fromDatePicker.valueProperty().addListener((o, a, b) -> loadAll());
        toDatePicker.valueProperty().addListener((o, a, b) -> loadAll());
        cashierFilterCombo.valueProperty().addListener((o, a, b) -> loadSalesTable());
        paymentMethodFilterCombo.valueProperty().addListener((o, a, b) -> loadSalesTable());
        saleStatusFilterCombo.valueProperty().addListener((o, a, b) -> loadSalesTable());
        clearReportFiltersButton.setOnAction(e -> {
            cashierFilterCombo.getSelectionModel().select(0);
            paymentMethodFilterCombo.getSelectionModel().select(0);
            saleStatusFilterCombo.getSelectionModel().select(0);
        });
        viewOutOfStockButton.setOnAction(e -> {
            if (outOfStockNames.isEmpty()) Ui.info("Out of stock", "No product is out of stock.");
            else Ui.info("Out of stock (" + outOfStockNames.size() + ")", String.join("\n", outOfStockNames));
        });
        loadAll();
    }

    private LocalDate from() { return fromDatePicker.getValue(); }
    private LocalDate to() { return toDatePicker.getValue(); }

    private boolean validRange() {
        if (from() == null || to() == null) { Ui.error("Choose both dates."); return false; }
        if (from().isAfter(to())) { Ui.error("The start date is after the end date."); return false; }
        return true;
    }

    private void loadAll() {
        long requestVersion = ++reportLoadVersion;
        if (!validRange()) {
            ++salesTableLoadVersion;
            salesReportTable.getItems().clear();
            salesReportCountLabel.setText(Ui.plural(0, "invoice"));
            return;
        }
        LocalDate f = from(), t = to();
        record Data(BigDecimal total, ProfitSummary profit, List<DailySales> daily, List<SalesByPaymentMethod> methods,
                    List<SalesByCategory> categories, List<SalesByCashier> cashiers, List<TopSellingProduct> top,
                    InventoryValue inventory, List<OutOfStockProduct> out) { }
        Async.run(() -> {
            ReportService r = AppContext.get().reports;
            return new Data(r.getTotalSales(f, t), r.getProfitSummary(f, t), r.getSalesByDay(f, t),
                    r.getSalesByPaymentMethod(f, t), r.getSalesByCategory(f, t), r.getSalesByCashier(f, t),
                    r.getTopProducts(10, f, t), r.getInventoryValue(), r.getOutOfStock());
        }, d -> {
            if (requestVersion != reportLoadVersion) return;
            totalSalesValue.setText(Ui.moneyC(d.total()));
            revenueValue.setText(Ui.moneyC(d.profit().revenue()));
            costValue.setText(Ui.moneyC(d.profit().cost()));
            grossProfitValue.setText(Ui.moneyC(d.profit().profit()));

            XYChart.Series<String, Number> trend = new XYChart.Series<>();
            trend.setName("Sales");
            d.daily().forEach(x -> trend.getData().add(new XYChart.Data<>(x.date().toString(), x.total())));
            salesTrendChart.getData().setAll(List.of(trend));

            paymentMethodChart.setData(FXCollections.observableArrayList(d.methods().stream()
                    .map(m -> new PieChart.Data(Ui.capitalize(m.method()), m.total().doubleValue())).toList()));

            XYChart.Series<String, Number> cat = new XYChart.Series<>();
            d.categories().forEach(c -> cat.getData().add(new XYChart.Data<>(c.name(), c.total())));
            salesByCategoryChart.getData().setAll(List.of(cat));

            XYChart.Series<String, Number> cash = new XYChart.Series<>();
            d.cashiers().forEach(c -> cash.getData().add(new XYChart.Data<>(c.fullName(), c.total())));
            salesByCashierChart.getData().setAll(List.of(cash));

            topProductsTable.getItems().setAll(d.top());
            inventoryValueLabel.setText(Ui.moneyC(d.inventory().totalValue()));
            outOfStockCountLabel.setText(String.valueOf(d.out().size()));
            outOfStockNames = d.out().stream().map(o -> o.name() + " (min " + o.reorderLevel() + ")").toList();
        });
        loadSalesTable();
    }

    private void loadSalesTable() {
        long requestVersion = ++salesTableLoadVersion;
        if (from() == null || to() == null || from().isAfter(to())) return;
        User cashier = cashierFilterCombo.getValue();
        String method = paymentMethodFilterCombo.getValue();
        String status = saleStatusFilterCombo.getValue();
        SalesFilter filter = new SalesFilter(from(), to(),
                cashier == null ? null : cashier.getUserId(),
                method == null || method.startsWith("All ") ? null : method.toLowerCase(),
                status == null || status.startsWith("All ") ? null : status.toLowerCase());
        Async.run(() -> AppContext.get().reports.getSalesReport(filter), rows -> {
            if (requestVersion != salesTableLoadVersion) return;
            salesReportTable.getItems().setAll(rows);
            salesReportCountLabel.setText(Ui.plural(rows.size(), "invoice"));
        });
    }
}
