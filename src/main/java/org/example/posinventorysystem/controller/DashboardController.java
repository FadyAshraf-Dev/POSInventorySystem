package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.repo.ReportRepository.DailySales;
import org.example.posinventorysystem.repo.ReportRepository.ProfitSummary;
import org.example.posinventorysystem.repo.ReportRepository.TopSellingProduct;
import org.example.posinventorysystem.service.CurrentUser;
import org.example.posinventorysystem.service.ReportService;
import org.example.posinventorysystem.service.dto.DashboardSummary;
import org.example.posinventorysystem.service.dto.SaleReportRow;
import org.example.posinventorysystem.service.dto.SalesFilter;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Dashboard (admin): KPIs, sales chart (daily / weekly / monthly), stock alerts, latest sales and top products. */
public class DashboardController extends PageController {
    @FXML private Label greetingLabel, updatedLabel, totalSalesValue, totalSalesDelta, netRevenueValue, netRevenueDelta,
            totalOrdersValue, totalOrdersDelta, totalProductsValue, totalProductsDelta, dateRangeLabel, rangeHintLabel,
            periodTotalLabel, periodDeltaLabel, legendCurrentLabel, legendPreviousLabel, outCountBadge, lowCountBadge;
    @FXML private Button addProductButton, newPurchaseButton, salesHistoryButton, reportsButton,
            viewAllAlertsButton, viewAllTransactionsButton;
    @FXML private ToggleButton dailyChip, weeklyChip, monthlyChip;
    @FXML private LineChart<String, Number> salesChart;
    @FXML private CategoryAxis salesXAxis;
    @FXML private NumberAxis salesYAxis;
    @FXML private VBox alertsList, alertsEmptyState, topSellingList, recentActivityList;
    @FXML private TableView<SaleReportRow> transactionsTable;
    @FXML private TableColumn<SaleReportRow, String> invoiceCol, cashierCol, dateCol, paymentCol, totalCol;
    @FXML private TableColumn<SaleReportRow, SaleReportRow> statusCol;

    private enum Mode { DAILY, WEEKLY, MONTHLY }

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM");
    private static final DateTimeFormatter DAY_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy");

    private Mode mode = Mode.DAILY;

    @FXML
    private void initialize() {
        setupChrome(View.DASHBOARD);

        Ui.textColumn(invoiceCol, SaleReportRow::invoiceNo);
        Ui.textColumn(cashierCol, SaleReportRow::cashierName);
        Ui.textColumn(dateCol, r -> Ui.dateTime(r.date()));
        Ui.textColumn(paymentCol, r -> r.paymentMethods() == null ? "-" : r.paymentMethods());
        Ui.badgeColumn(statusCol, r -> Ui.capitalize(r.status()), r -> SalesController.statusBadge(r.status()));
        Ui.numberColumn(totalCol, r -> Ui.moneyC(r.total()));

        ToggleGroup group = new ToggleGroup();
        dailyChip.setToggleGroup(group);
        weeklyChip.setToggleGroup(group);
        monthlyChip.setToggleGroup(group);
        dailyChip.setSelected(true);
        // never leave the group empty: clicking the selected chip keeps it selected
        group.selectedToggleProperty().addListener((o, old, now) -> { if (now == null && old != null) old.setSelected(true); });
        dailyChip.setOnAction(e -> { mode = Mode.DAILY; loadChart(); });
        weeklyChip.setOnAction(e -> { mode = Mode.WEEKLY; loadChart(); });
        monthlyChip.setOnAction(e -> { mode = Mode.MONTHLY; loadChart(); });

        addProductButton.setOnAction(e -> Navigator.show(View.PRODUCTS));
        newPurchaseButton.setOnAction(e -> Navigator.show(View.NEW_PURCHASE));
        salesHistoryButton.setOnAction(e -> Navigator.show(View.SALES));
        reportsButton.setOnAction(e -> Navigator.show(View.REPORTS));
        viewAllAlertsButton.setOnAction(e -> Navigator.show(View.INVENTORY));
        viewAllTransactionsButton.setOnAction(e -> Navigator.show(View.SALES));

        String first = CurrentUser.isLoggedIn() ? CurrentUser.getUser().getFullName().split("\\s+")[0] : "";
        int h = LocalDateTime.now().getHour();
        greetingLabel.setText((h < 12 ? "Good morning" : h < 18 ? "Good afternoon" : "Good evening") + ", " + first);

        alertsList.getChildren().clear();
        topSellingList.getChildren().clear();
        recentActivityList.getChildren().clear();
        loadSummary();
        loadChart();
    }

    // ---- KPIs, alerts, tables ---------------------------------------------------------------------

    private void loadSummary() {
        LocalDate today = LocalDate.now();
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate prevStart = monthStart.minusMonths(1);
        // Compare like-for-like elapsed periods, not (for example) 7 days against 30 days.
        LocalDate prevEnd = prevStart.withDayOfMonth(Math.min(today.getDayOfMonth(), prevStart.lengthOfMonth()));
        record Data(DashboardSummary summary, BigDecimal monthSales, BigDecimal prevSales, ProfitSummary monthProfit,
                    ProfitSummary prevProfit, long monthOrders, long prevOrders, int products,
                    List<SaleReportRow> latest) { }
        Async.run(() -> {
            ReportService r = AppContext.get().reports;
            return new Data(r.getDashboard(), r.getTotalSales(monthStart, today), r.getTotalSales(prevStart, prevEnd),
                    r.getProfitSummary(monthStart, today), r.getProfitSummary(prevStart, prevEnd),
                    r.getSalesByDay(monthStart, today).stream().mapToLong(DailySales::invoiceCount).sum(),
                    r.getSalesByDay(prevStart, prevEnd).stream().mapToLong(DailySales::invoiceCount).sum(),
                    AppContext.get().products.getAll().size(),
                    r.getSalesReport(new SalesFilter(today.minusDays(30), today, null, null, null)));
        }, d -> {
            updatedLabel.setText("Updated " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
            totalSalesValue.setText(Ui.money(d.monthSales()));
            setDelta(totalSalesDelta, d.monthSales(), d.prevSales());
            netRevenueValue.setText(Ui.money(d.monthProfit().revenue()));
            setDelta(netRevenueDelta, d.monthProfit().revenue(), d.prevProfit().revenue());
            totalOrdersValue.setText(String.valueOf(d.monthOrders()));
            setDelta(totalOrdersDelta, BigDecimal.valueOf(d.monthOrders()), BigDecimal.valueOf(d.prevOrders()));
            totalProductsValue.setText(String.valueOf(d.products()));
            totalProductsDelta.setText("");

            showAlerts(d.summary().lowStock());
            showTopProducts(d.summary().topProductsThisMonth());

            List<SaleReportRow> latest = d.latest().stream()
                    .sorted((a, b) -> b.date().compareTo(a.date())).limit(8).toList();
            transactionsTable.getItems().setAll(latest);
            showActivity(latest);
        });
    }

    private void setDelta(Label label, BigDecimal current, BigDecimal previous) {
        label.getStyleClass().removeAll("delta-up", "delta-down");
        if (previous == null || previous.signum() == 0) {
            label.setText(current.signum() > 0 ? "▲ new" : "–");
            label.getStyleClass().add("delta-up");
            return;
        }
        BigDecimal pct = current.subtract(previous).multiply(BigDecimal.valueOf(100)).divide(previous, 1, RoundingMode.HALF_UP);
        boolean up = pct.signum() >= 0;
        label.setText((up ? "▲ " : "▼ ") + pct.abs().toPlainString() + "%");
        label.getStyleClass().add(up ? "delta-up" : "delta-down");
    }

    private void showAlerts(List<Product> lowStock) {
        alertsList.getChildren().clear();
        long out = lowStock.stream().filter(p -> p.getQuantityInStock() == 0).count();
        outCountBadge.setText(out + " out");
        lowCountBadge.setText((lowStock.size() - out) + " low");
        boolean empty = lowStock.isEmpty();
        Ui.show(alertsList, !empty);
        Ui.show(alertsEmptyState, empty);
        Ui.show(viewAllAlertsButton, !empty);
        viewAllAlertsButton.setText("View all " + lowStock.size() + " items →");

        // out-of-stock first, then the lowest stock
        List<Product> sorted = lowStock.stream()
                .sorted(Comparator.comparingInt(Product::getQuantityInStock)).limit(5).toList();
        for (Product p : sorted) {
            boolean isOut = p.getQuantityInStock() == 0;
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add(isOut ? "alert-row-out" : "alert-row");
            StackPane tile = new StackPane(icon(isOut ? "M5.6 5.6l12.8 12.8M18.4 5.6L5.6 18.4" : "M12 3l10 18H2zM12 10v5M12 18h.01",
                    isOut ? "icon-white" : "icon"));
            tile.getStyleClass().add(isOut ? "tile-red-solid" : "tile-amber");
            tile.setPrefSize(32, 32);
            tile.setMinSize(32, 32);
            Label name = new Label(p.getProductName());
            name.getStyleClass().add(isOut ? "row-title-bold" : "row-title");
            Label info = new Label(p.getQuantityInStock() + " in stock · Min " + p.getReorderLevel());
            info.getStyleClass().add(isOut ? "text-red" : "muted");
            VBox text = new VBox(2, name, info);
            HBox.setHgrow(text, javafx.scene.layout.Priority.ALWAYS);
            row.getChildren().addAll(tile, text, Ui.badge(isOut ? "Out of stock" : "Low stock", isOut ? "badge-red" : "badge-amber"));
            alertsList.getChildren().add(row);
        }
    }

    private void showTopProducts(List<TopSellingProduct> top) {
        topSellingList.getChildren().clear();
        int rank = 1;
        for (TopSellingProduct p : top.stream().limit(5).toList()) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row");
            Label r = new Label(String.valueOf(rank++));
            r.getStyleClass().add("rank");
            Label name = new Label(p.name());
            name.getStyleClass().add("row-title");
            Label sold = new Label(p.qtySold() + " sold");
            sold.getStyleClass().add("muted");
            VBox text = new VBox(name, sold);
            HBox.setHgrow(text, javafx.scene.layout.Priority.ALWAYS);
            Label revenue = new Label(Ui.moneyC(p.revenue()));
            revenue.getStyleClass().add("row-title");
            row.getChildren().addAll(r, text, revenue);
            topSellingList.getChildren().add(row);
        }
        if (top.isEmpty()) {
            Label none = new Label("No sales this month yet.");
            none.getStyleClass().add("muted");
            topSellingList.getChildren().add(none);
        }
    }

    private void showActivity(List<SaleReportRow> latest) {
        recentActivityList.getChildren().clear();
        for (SaleReportRow s : latest.stream().limit(5).toList()) {
            HBox row = new HBox(12);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("list-row-tall");
            StackPane tile = new StackPane(icon("M6 3h12v18l-3-2-3 2-3-2-3 2z", "icon"));
            tile.getStyleClass().add("tile-blue");
            tile.setPrefSize(32, 32);
            tile.setMinSize(32, 32);
            Label title = new Label("Invoice " + s.invoiceNo() + " · " + Ui.capitalize(s.status()));
            title.getStyleClass().add("row-title");
            Label sub = new Label(s.cashierName() + " · " + Ui.dateTime(s.date()));
            sub.getStyleClass().add("muted");
            VBox text = new VBox(title, sub);
            HBox.setHgrow(text, javafx.scene.layout.Priority.ALWAYS);
            Label amount = new Label(Ui.moneyC(s.total()));
            amount.getStyleClass().add("row-title");
            row.getChildren().addAll(tile, text, amount);
            recentActivityList.getChildren().add(row);
        }
        if (latest.isEmpty()) {
            Label none = new Label("No activity yet.");
            none.getStyleClass().add("muted");
            recentActivityList.getChildren().add(none);
        }
    }

    private static SVGPath icon(String content, String style) {
        SVGPath p = new SVGPath();
        p.setContent(content);
        p.getStyleClass().add(style);
        return p;
    }

    // ---- sales chart ---------------------------------------------------------------------------------

    /** One bucket of the chart: a range of days. */
    private record Bucket(LocalDate from, LocalDate to, String label) { }

    private List<Bucket> buckets(Mode m, LocalDate end, int shift) {
        List<Bucket> list = new ArrayList<>();
        switch (m) {
            case DAILY -> {
                for (int i = 13; i >= 0; i--) {
                    LocalDate d = end.minusDays(i + 14L * shift);
                    list.add(new Bucket(d, d, d.format(DAY)));
                }
            }
            case WEEKLY -> {
                for (int i = 7; i >= 0; i--) {
                    LocalDate to = end.minusDays(7L * i + 56L * shift);
                    list.add(new Bucket(to.minusDays(6), to, to.minusDays(6).format(DAY)));
                }
            }
            case MONTHLY -> {
                for (int i = 5; i >= 0; i--) {
                    YearMonth ym = YearMonth.from(end).minusMonths(i + 6L * shift);
                    list.add(new Bucket(ym.atDay(1), ym.atEndOfMonth(), ym.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH)));
                }
            }
        }
        return list;
    }

    private void loadChart() {
        LocalDate today = LocalDate.now();
        Mode m = mode;
        List<Bucket> current = buckets(m, today, 0);
        List<Bucket> previous = buckets(m, today, 1);
        LocalDate from = previous.get(0).from();
        LocalDate to = current.get(current.size() - 1).to();
        Async.run(() -> AppContext.get().reports.getSalesByDay(from, to), daily -> {
            if (m != mode) return;       // the user already clicked another chip
            Map<LocalDate, BigDecimal> byDay = new HashMap<>();
            daily.forEach(d -> byDay.merge(d.date(), d.total(), BigDecimal::add));

            XYChart.Series<String, Number> cur = new XYChart.Series<>();
            XYChart.Series<String, Number> prev = new XYChart.Series<>();
            cur.setName("Current");
            prev.setName("Previous");
            BigDecimal curTotal = BigDecimal.ZERO, prevTotal = BigDecimal.ZERO;
            for (int i = 0; i < current.size(); i++) {
                BigDecimal c = sum(byDay, current.get(i));
                BigDecimal p = sum(byDay, previous.get(i));
                curTotal = curTotal.add(c);
                prevTotal = prevTotal.add(p);
                cur.getData().add(new XYChart.Data<>(current.get(i).label(), c));
                prev.getData().add(new XYChart.Data<>(current.get(i).label(), p));
            }
            salesChart.getData().setAll(List.of(cur, prev));   // first series = solid blue in the CSS

            Bucket c0 = current.get(0), cN = current.get(current.size() - 1);
            Bucket p0 = previous.get(0), pN = previous.get(previous.size() - 1);
            dateRangeLabel.setText(c0.from().format(DAY) + " – " + cN.to().format(DAY_YEAR));
            rangeHintLabel.setText(switch (m) {
                case DAILY -> "· Last 14 days";
                case WEEKLY -> "· Last 8 weeks";
                case MONTHLY -> "· Last 6 months";
            });
            legendCurrentLabel.setText("Current · " + c0.from().format(DAY) + " – " + cN.to().format(DAY));
            legendPreviousLabel.setText("Previous · " + p0.from().format(DAY) + " – " + pN.to().format(DAY));
            periodTotalLabel.setText(Ui.moneyC(curTotal));
            setDelta(periodDeltaLabel, curTotal, prevTotal);
        });
    }

    private static BigDecimal sum(Map<LocalDate, BigDecimal> byDay, Bucket b) {
        BigDecimal s = BigDecimal.ZERO;
        for (LocalDate d = b.from(); !d.isAfter(b.to()); d = d.plusDays(1)) s = s.add(byDay.getOrDefault(d, BigDecimal.ZERO));
        return s;
    }
}
