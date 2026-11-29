package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Customer;
import org.example.posinventorysystem.model.Payment;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.model.Sale;
import org.example.posinventorysystem.model.User;
import org.example.posinventorysystem.repo.*;
import org.example.posinventorysystem.repo.ReportRepository.*;
import org.example.posinventorysystem.service.dto.DashboardSummary;
import org.example.posinventorysystem.service.dto.SaleReportRow;
import org.example.posinventorysystem.service.dto.SalesFilter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;


public class ReportService {
    private final ReportRepository reports = new ReportRepository();
    private final ProductRepository productRepo = new ProductRepository();
    private final SaleRepository saleRepo = new SaleRepository();
    private final PaymentRepository paymentRepo = new PaymentRepository();
    private final UserRepository userRepo = new UserRepository();
    private final CustomerRepository customerRepo = new CustomerRepository();

    public DashboardSummary getDashboard() {
        CurrentUser.requireAdmin();
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        return new DashboardSummary(
                reports.totalSales(dayStart, dayEnd),
                reports.profitSummary(dayStart, dayEnd),
                productRepo.findLowStock(),
                reports.topSellingProducts(monthStart, dayEnd, 5));
    }

    /** The sales table: one row per invoice, with cashier / customer names and payment methods. */
    public List<SaleReportRow> getSalesReport(SalesFilter filter) {
        CurrentUser.requireAdmin();
        Check.that(filter != null && filter.from() != null && filter.to() != null, "Choose both dates.");
        Check.that(!filter.from().isAfter(filter.to()), "The start date is after the end date.");

        return ServiceTx.run(conn -> {
            Map<Integer, String> cashiers = new HashMap<>();
            Map<Integer, String> customers = new HashMap<>();
            List<SaleReportRow> rows = new ArrayList<>();

            for (Sale s : saleRepo.findByDateRange(conn, filter.from().atStartOfDay(),
                    filter.to().plusDays(1).atStartOfDay())) {
                if (filter.status() != null && !filter.status().equals(s.getStatus())) continue;
                if (filter.cashierId() != null && !filter.cashierId().equals(s.getUserId())) continue;

                List<String> methods = new ArrayList<>(paymentRepo.findBySaleId(conn, s.getSaleId()).stream()
                        .map(Payment::getMethod).distinct().sorted().toList());
                if (filter.paymentMethod() != null && !methods.contains(filter.paymentMethod())) continue;

                String cashier = cashiers.get(s.getUserId());
                if (cashier == null) {
                    cashier = userRepo.findById(conn, s.getUserId()).map(User::getFullName).orElse("#" + s.getUserId());
                    cashiers.put(s.getUserId(), cashier);
                }
                String customer = "Walk-in";
                if (s.getCustomerId() != null) {
                    customer = customers.get(s.getCustomerId());
                    if (customer == null) {
                        customer = customerRepo.findById(conn, s.getCustomerId())
                                .map(Customer::getCustomerName).orElse("#" + s.getCustomerId());
                        customers.put(s.getCustomerId(), customer);
                    }
                }
                rows.add(new SaleReportRow(s.getInvoiceNo(), s.getSaleDate(), cashier, customer,
                        s.getTotal(), s.getStatus(), String.join(", ", methods)));
            }
            return rows;
        });
    }

    /** UML order: (top, from, to). */
    public List<TopSellingProduct> getTopProducts(int top, LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.topSellingProducts(start(from), end(to), top);
    }

    /** All non-deleted products with their stock (the stock report table). */
    public List<Product> getStockReport() {
        CurrentUser.requireAdmin();
        return productRepo.findAll();
    }

    /** Gross profit for the period: after invoice discounts, before tax. */
    public BigDecimal getProfit(LocalDate from, LocalDate to) {
        return getProfitSummary(from, to).profit();
    }

    /** Revenue, cost and profit (for the profit card). */
    public ProfitSummary getProfitSummary(LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.profitSummary(start(from), end(to));
    }

    // ---- extra figures for the charts -------------------------------------------------

    public BigDecimal getTotalSales(LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.totalSales(start(from), end(to));
    }

    public List<DailySales> getSalesByDay(LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.salesByDay(start(from), end(to));
    }

    public List<MonthlySales> getSalesByMonth(int year) {
        CurrentUser.requireAdmin();
        return reports.salesByMonth(year);
    }

    public List<SalesByPaymentMethod> getSalesByPaymentMethod(LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.salesByPaymentMethod(start(from), end(to));
    }

    public List<SalesByCashier> getSalesByCashier(LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.salesByCashier(start(from), end(to));
    }

    public List<SalesByCategory> getSalesByCategory(LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.salesByCategory(start(from), end(to));
    }

    public List<PurchasesBySupplier> getPurchasesBySupplier(LocalDate from, LocalDate to) {
        CurrentUser.requireAdmin();
        return reports.purchasesBySupplier(start(from), end(to));
    }

    public InventoryValue getInventoryValue() {
        CurrentUser.requireAdmin();
        return reports.inventoryValue();
    }

    public List<OutOfStockProduct> getOutOfStock() {
        CurrentUser.requireAdmin();
        return reports.findOutOfStock();
    }

    private static LocalDateTime start(LocalDate from) {
        Check.that(from != null, "Choose a start date.");
        return from.atStartOfDay();
    }

    private static LocalDateTime end(LocalDate toInclusive) {
        Check.that(toInclusive != null, "Choose an end date.");
        return toInclusive.plusDays(1).atStartOfDay();
    }
}
