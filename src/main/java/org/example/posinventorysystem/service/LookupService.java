package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.*;
import org.example.posinventorysystem.repo.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * Read-only "joined" views for the screens (names instead of ids, items of an invoice, ...).
 * The other services return plain table rows; the lists/detail pages need names and child rows,
 * and joining them here keeps SQL and permission checks out of the controllers.
 */
public class LookupService {

    // ---- result types ------------------------------------------------------------------------

    public record SaleRow(Sale sale, String customerName, String cashierName, String payments) { }

    public record SaleItemView(String productName, String barcode, int quantity,
                               BigDecimal unitPrice, BigDecimal discount, BigDecimal lineTotal) { }

    /** customerState: NONE (walk-in, no customer id) | FOUND | UNKNOWN (id set but row not found). */
    public record SaleDetail(Sale sale, String customerState, Customer customer, String cashierName,
                             List<SaleItemView> items, List<Payment> payments) { }

    public record PurchaseRow(Purchase purchase, String supplierName, int itemCount) { }

    public record PurchaseItemView(String productName, String barcode, int quantity,
                                   BigDecimal unitCost, BigDecimal lineTotal) { }

    /** supplier / createdBy may be null when the row cannot be found any more. */
    public record PurchaseDetail(Purchase purchase, Supplier supplier, String createdBy,
                                 List<PurchaseItemView> items) { }

    public record ReturnRow(Movement movement, String productName, String barcode, String userName) { }

    private final SaleRepository saleRepo = new SaleRepository();
    private final SaleItemRepository saleItemRepo = new SaleItemRepository();
    private final PaymentRepository paymentRepo = new PaymentRepository();
    private final CustomerRepository customerRepo = new CustomerRepository();
    private final UserRepository userRepo = new UserRepository();
    private final ProductRepository productRepo = new ProductRepository();
    private final PurchaseRepository purchaseRepo = new PurchaseRepository();
    private final PurchaseItemRepository purchaseItemRepo = new PurchaseItemRepository();
    private final SupplierRepository supplierRepo = new SupplierRepository();
    private final MovementRepository movementRepo = new MovementRepository();

    // ---- sales -------------------------------------------------------------------------------

    /** Sales history rows (both dates inclusive). A cashier sees only his own invoices; the admin sees all. */
    public List<SaleRow> getSaleRows(LocalDate from, LocalDate toInclusive) {
        User me = CurrentUser.requireLogin();
        Check.that(from != null && toInclusive != null, "Choose both dates.");
        Check.that(!from.isAfter(toInclusive), "The start date is after the end date.");

        return ServiceTx.run(conn -> {
            Map<Integer, String> users = new HashMap<>();
            Map<Integer, String> customers = new HashMap<>();
            List<SaleRow> rows = new ArrayList<>();
            for (Sale s : saleRepo.findByDateRange(conn, from.atStartOfDay(), toInclusive.plusDays(1).atStartOfDay())) {
                if (!CurrentUser.isAdmin() && !Objects.equals(s.getUserId(), me.getUserId())) continue;

                String cashier = users.get(s.getUserId());
                if (cashier == null) {
                    cashier = userRepo.findById(conn, s.getUserId()).map(User::getFullName).orElse("Unknown user");
                    users.put(s.getUserId(), cashier);
                }
                String customer = "Walk-in Customer";
                if (s.getCustomerId() != null) {
                    customer = customers.get(s.getCustomerId());
                    if (customer == null) {
                        customer = customerRepo.findById(conn, s.getCustomerId())
                                .map(Customer::getCustomerName).orElse("Unknown customer");
                        customers.put(s.getCustomerId(), customer);
                    }
                }
                List<String> methods = paymentRepo.findBySaleId(conn, s.getSaleId()).stream()
                        .map(Payment::getMethod).distinct().sorted().toList();
                rows.add(new SaleRow(s, customer, cashier, String.join(" + ", methods)));
            }
            return rows;
        });
    }

    public SaleDetail getSaleDetail(int saleId) {
        User me = CurrentUser.requireLogin();
        return ServiceTx.run(conn -> {
            Sale sale = saleRepo.findById(conn, saleId).orElseThrow(() -> new BusinessException("Sale not found."));
            if (!CurrentUser.isAdmin() && !Objects.equals(sale.getUserId(), me.getUserId())) {
                throw new AccessDeniedException("You can only open your own invoices.");
            }
            String state = "NONE";
            Customer customer = null;
            if (sale.getCustomerId() != null) {
                customer = customerRepo.findById(conn, sale.getCustomerId()).orElse(null);
                state = customer == null ? "UNKNOWN" : "FOUND";
            }
            String cashier = userRepo.findById(conn, sale.getUserId()).map(User::getFullName).orElse("Unknown user");

            List<SaleItemView> items = new ArrayList<>();
            for (SaleItem i : saleItemRepo.findBySaleId(conn, saleId)) {
                Product p = productRepo.findById(conn, i.getProductId()).orElse(null);
                items.add(new SaleItemView(p == null ? "Unknown product" : p.getProductName(),
                        p == null ? null : p.getBarcode(), i.getQuantity(), i.getUnitPrice(),
                        i.getDiscount() == null ? BigDecimal.ZERO : i.getDiscount(), i.getLineTotal()));
            }
            return new SaleDetail(sale, state, customer, cashier, items, paymentRepo.findBySaleId(conn, saleId));
        });
    }

    // ---- purchases (admin) -------------------------------------------------------------------

    public List<PurchaseRow> getPurchaseRows(LocalDate from, LocalDate toInclusive) {
        CurrentUser.requireAdmin();
        Check.that(from != null && toInclusive != null, "Choose both dates.");
        Check.that(!from.isAfter(toInclusive), "The start date is after the end date.");
        return ServiceTx.run(conn -> {
            Map<Integer, String> suppliers = new HashMap<>();
            List<PurchaseRow> rows = new ArrayList<>();
            for (Purchase p : purchaseRepo.findByDateRange(conn, from.atStartOfDay(), toInclusive.plusDays(1).atStartOfDay())) {
                String name = suppliers.get(p.getSupplierId());
                if (name == null) {
                    name = supplierRepo.findById(conn, p.getSupplierId()).map(Supplier::getSupplierName).orElse("Unknown supplier");
                    suppliers.put(p.getSupplierId(), name);
                }
                int count = purchaseItemRepo.findByPurchaseId(conn, p.getPurchaseId()).size();
                rows.add(new PurchaseRow(p, name, count));
            }
            return rows;
        });
    }

    public PurchaseDetail getPurchaseDetail(int purchaseId) {
        CurrentUser.requireAdmin();
        return ServiceTx.run(conn -> {
            Purchase p = purchaseRepo.findById(conn, purchaseId).orElseThrow(() -> new BusinessException("Purchase not found."));
            Supplier supplier = supplierRepo.findById(conn, p.getSupplierId()).orElse(null);
            String by = userRepo.findById(conn, p.getUserId()).map(User::getFullName).orElse(null);
            List<PurchaseItemView> items = new ArrayList<>();
            for (PurchaseItem i : purchaseItemRepo.findByPurchaseId(conn, purchaseId)) {
                Product prod = productRepo.findById(conn, i.getProductId()).orElse(null);
                items.add(new PurchaseItemView(prod == null ? "Unknown product" : prod.getProductName(),
                        prod == null ? null : prod.getBarcode(), i.getQuantity(), i.getUnitCost(), i.getLineTotal()));
            }
            return new PurchaseDetail(p, supplier, by, items);
        });
    }

    // ---- returns -----------------------------------------------------------------------------

    /** The 'return' rows of the stock ledger. A cashier sees the returns he processed; the admin sees all. */
    public List<ReturnRow> getReturns() {
        User me = CurrentUser.requireLogin();
        return ServiceTx.run(conn -> {
            Map<Integer, Product> products = new HashMap<>();
            Map<Integer, String> users = new HashMap<>();
            List<ReturnRow> rows = new ArrayList<>();
            for (Movement m : movementRepo.findAll(conn)) {
                if (!"return".equals(m.getMovementType())) continue;
                if (!CurrentUser.isAdmin() && !Objects.equals(m.getUserId(), me.getUserId())) continue;

                Product p = products.computeIfAbsent(m.getProductId(), id -> {
                    try { return productRepo.findById(conn, id).orElse(null); }
                    catch (java.sql.SQLException e) { throw new RepositoryException("Could not read product.", e); }
                });
                String user = users.get(m.getUserId());
                if (user == null) {
                    user = userRepo.findById(conn, m.getUserId()).map(User::getFullName).orElse("Unknown user");
                    users.put(m.getUserId(), user);
                }
                rows.add(new ReturnRow(m, p == null ? "Unknown product" : p.getProductName(),
                        p == null ? null : p.getBarcode(), user));
            }
            rows.sort(Comparator.comparing((ReturnRow r) -> r.movement().getMovementDate(),
                    Comparator.nullsLast(Comparator.reverseOrder())));
            return rows;
        });
    }

    // ---- counts for the Categories / Units pages (admin) -------------------------------------

    public Map<Integer, Long> countProductsByCategory() {
        CurrentUser.requireAdmin();
        Map<Integer, Long> map = new HashMap<>();
        for (Product p : productRepo.findAll()) {
            if (p.getCategoryId() != null) map.merge(p.getCategoryId(), 1L, Long::sum);
        }
        return map;
    }

    public Map<Integer, Long> countProductsByUnit() {
        CurrentUser.requireAdmin();
        Map<Integer, Long> map = new HashMap<>();
        for (Product p : productRepo.findAll()) {
            if (p.getUnitId() != null) map.merge(p.getUnitId(), 1L, Long::sum);
        }
        return map;
    }
}
