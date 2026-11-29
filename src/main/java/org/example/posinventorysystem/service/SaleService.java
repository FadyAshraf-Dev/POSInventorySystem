package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.*;
import org.example.posinventorysystem.repo.*;
import org.example.posinventorysystem.service.dto.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * The cashier's brain: checkout, refund, receipts and sales lookups.
 */
public class SaleService {
    private static final Set<String> METHODS = Set.of("cash", "card", "mobile", "other");

    private final ProductRepository productRepo = new ProductRepository();
    private final SaleRepository saleRepo = new SaleRepository();
    private final SaleItemRepository saleItemRepo = new SaleItemRepository();
    private final PaymentRepository paymentRepo = new PaymentRepository();
    private final MovementRepository movementRepo = new MovementRepository();
    private final SettingRepository settingRepo = new SettingRepository();

   
   public SaleTotals calculate(CheckoutRequest req) {
        CurrentUser.requireLogin();
        Validator.validateSale(req);
        return ServiceTx.run(conn -> {
            PricedCart c = priceCart(conn, req);
            return new SaleTotals(c.subtotal(), c.discount(), c.tax(), c.total());
        });
    }

    public String generateInvoiceNo() {
        CurrentUser.requireLogin();
        return ServiceTx.run(this::nextInvoiceNo);
    }

    public SaleReceipt completeSale(int cashierId, CheckoutRequest req) {
        CurrentUser.requireLogin();
        Validator.validateSale(req);

        return ServiceTx.run(conn -> {
            PricedCart cart = priceCart(conn, req);
            PaymentPlan plan = planPayments(req.payments(), cart.total());

            Sale sale = newSale(cashierId, req.customerId(), cart, nextInvoiceNo(conn), "completed");
            int saleId = saleRepo.insert(conn, sale);

            for (SaleItem item : cart.items()) {
                item.setSaleId(saleId);
                saleItemRepo.insert(conn, item);

                Product product = cart.products().get(item.getProductId());
                if (!productRepo.adjustStock(conn, item.getProductId(), -item.getQuantity())) {
                    // rolls everything back; ServiceTx re-throws this with its message
                    throw new InsufficientStockException(product.getProductName(), item.getQuantity());
                }
                movementRepo.insert(conn, MovementFactory.of(item.getProductId(), "sale",
                        -item.getQuantity(), saleId, "Sale " + sale.getInvoiceNo(), cashierId));
            }

            for (Payment payment : plan.toRecord()) {
                payment.setSaleId(saleId);
                paymentRepo.insert(conn, payment);
            }
            return buildReceipt(conn, sale, plan.change());
        });
    }

    // =====================================================================
    // Refund (admin)
    // =====================================================================

    /**
     * Refunds a completed sale as a whole: every item goes back to stock, the ledger gets
     * 'return' rows, and the sale becomes 'refunded' (so it no longer counts in the reports).
     * All or nothing, and a sale can be refunded only once.
     * NOTE: payments are an insert-only ledger, so the money paid back is not recorded.
     */
    public void refund(int saleId, String reason) {
        CurrentUser.requireAdmin();
        Check.that(reason != null && !reason.isBlank(), "Enter a reason for the refund.");
        int adminId = CurrentUser.getUser().getUserId();

        ServiceTx.run(conn -> {
            Sale sale = saleRepo.findById(conn, saleId)
                    .orElseThrow(() -> new BusinessException("Sale not found."));
            Check.that("completed".equals(sale.getStatus()), "Only completed sales can be refunded.");

            for (SaleItem item : saleItemRepo.findBySaleId(conn, saleId)) {
                if (!productRepo.adjustStock(conn, item.getProductId(), item.getQuantity())) {
                    throw new BusinessException("Cannot return stock: product #" + item.getProductId()
                            + " was deleted. Restore the product first.");
                }
                movementRepo.insert(conn, MovementFactory.of(item.getProductId(), "return", item.getQuantity(),
                        saleId, "Refund " + sale.getInvoiceNo() + ": " + reason.trim(), adminId));
            }
            sale.setStatus("refunded");
            return saleRepo.update(conn, sale);
        });
    }

    // =====================================================================
    // Lookups
    // =====================================================================

    public SaleReceipt getReceipt(int saleId) {
        CurrentUser.requireLogin();
        return ServiceTx.run(conn -> {
            Sale sale = saleRepo.findById(conn, saleId)
                    .orElseThrow(() -> new BusinessException("Sale not found."));
            return buildReceipt(conn, sale, BigDecimal.ZERO);
        });
    }

    public Optional<Sale> getByInvoiceNo(String invoiceNo) {
        CurrentUser.requireLogin();
        return saleRepo.findByInvoiceNo(invoiceNo == null ? "" : invoiceNo.trim());
    }

    /** Sales history screen: both dates inclusive. */
    public List<Sale> getByDateRange(LocalDate from, LocalDate toInclusive) {
        CurrentUser.requireLogin();
        Check.that(from != null && toInclusive != null, "Choose both dates.");
        return saleRepo.findByDateRange(from.atStartOfDay(), toInclusive.plusDays(1).atStartOfDay());
    }

    // =====================================================================
    // Internals
    // =====================================================================

    private record PricedCart(List<SaleItem> items, Map<Integer, Product> products,
                              BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal total) { }

    private record PaymentPlan(List<Payment> toRecord, BigDecimal change) { }

    /** Reads current prices/cost from the DB and computes subtotal, discount, tax and total. */
    private PricedCart priceCart(Connection conn, CheckoutRequest req) throws SQLException {
        Map<Integer, Product> products = new HashMap<>();
        List<SaleItem> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (CartLine line : req.lines()) {
            Check.that(line.quantity() > 0, "Quantity must be greater than zero.");
            Product p = productRepo.findById(conn, line.productId())
                    .orElseThrow(() -> new BusinessException("Product not found: #" + line.productId()));
            Check.that(p.isActive(), "'" + p.getProductName() + "' is not available for sale.");

            BigDecimal gross = p.getSellingPrice().multiply(BigDecimal.valueOf(line.quantity()));
            Check.that(line.discount().signum() >= 0 && line.discount().compareTo(gross) <= 0,
                    "Invalid discount for '" + p.getProductName() + "'.");
            BigDecimal lineTotal = gross.subtract(line.discount());

            SaleItem item = new SaleItem();
            item.setProductId(p.getProductId());
            item.setQuantity(line.quantity());
            item.setUnitPrice(p.getSellingPrice());
            item.setUnitCost(p.getCostPrice());   // snapshot: profit reports use this, not the live cost
            item.setDiscount(line.discount());
            item.setLineTotal(lineTotal);

            items.add(item);
            products.put(p.getProductId(), p);
            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal discount = req.invoiceDiscount();
        Check.that(discount.signum() >= 0 && discount.compareTo(subtotal) <= 0, "Invalid invoice discount.");

        BigDecimal taxRate = settingRepo.findAll(conn).stream().findFirst()
                .map(Setting::getTaxRate).orElse(BigDecimal.ZERO);
        BigDecimal taxable = subtotal.subtract(discount);
        BigDecimal tax = taxable.multiply(taxRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        return new PricedCart(items, products, subtotal, discount, tax, taxable.add(tax));
    }

    /**
     * Validates the payments and removes the change from the cash line(s),
     * so the stored payments add up to exactly the invoice total.
     */
    private PaymentPlan planPayments(List<PaymentLine> lines, BigDecimal total) {
        Check.that(!lines.isEmpty(), "Enter the payment.");
        List<Payment> payments = new ArrayList<>();
        BigDecimal paid = BigDecimal.ZERO;

        for (PaymentLine line : lines) {
            String method = line.method() == null ? "" : line.method().trim().toLowerCase();
            Check.that(METHODS.contains(method), "Unknown payment method: " + line.method());
            Check.that(line.amount() != null && line.amount().signum() > 0, "Payment amount must be greater than zero.");

            Payment p = new Payment();
            p.setMethod(method);
            p.setAmount(line.amount());
            p.setPaymentDate(LocalDateTime.now());
            payments.add(p);
            paid = paid.add(line.amount());
        }
        Check.that(paid.compareTo(total) >= 0, "Payment (" + paid + ") is less than the total (" + total + ").");

        BigDecimal change = paid.subtract(total);
        BigDecimal remaining = change;
        for (int i = payments.size() - 1; i >= 0 && remaining.signum() > 0; i--) {
            Payment p = payments.get(i);
            if (!"cash".equals(p.getMethod())) continue;
            BigDecimal take = remaining.min(p.getAmount());
            p.setAmount(p.getAmount().subtract(take));
            remaining = remaining.subtract(take);
        }
        Check.that(remaining.signum() == 0, "Change can only be given back from cash payments.");
        payments.removeIf(p -> p.getAmount().signum() == 0);
        return new PaymentPlan(payments, change);
    }

    private Sale newSale(int cashierId, Integer customerId, PricedCart cart, String invoiceNo, String status) {
        Sale sale = new Sale();
        sale.setInvoiceNo(invoiceNo);
        sale.setSaleDate(LocalDateTime.now());
        sale.setUserId(cashierId);
        sale.setCustomerId(customerId);
        sale.setSubtotal(cart.subtotal());
        sale.setDiscount(cart.discount());
        sale.setTax(cart.tax());
        sale.setTotal(cart.total());
        sale.setStatus(status);
        return sale;
    }

    /**
     * Next number in the form INV-2026-0001. The DB has a UNIQUE constraint on invoice_no, so if two
     * cashiers pay in the same millisecond one of them fails (RepositoryException) and just presses Pay again.
     */
    private String nextInvoiceNo(Connection conn) throws SQLException {
        String prefix = "INV-" + LocalDate.now().getYear() + "-";
        Optional<String> last = saleRepo.findLastInvoiceNo(conn);
        if (last.isEmpty()) return prefix + "0001";

        // Fast path: the newest sale is a normal invoice of this year.
        int n = parseNumber(last.get(), prefix);
        if (n < 0) {
            // The newest sale is from an older year: scan for the highest number of this year.
            n = 0;
            for (Sale s : saleRepo.findAll(conn)) {
                n = Math.max(n, parseNumber(s.getInvoiceNo(), prefix));
            }
        }
        return prefix + String.format("%04d", n + 1);
    }

    private static int parseNumber(String invoiceNo, String prefix) {
        if (invoiceNo == null || !invoiceNo.startsWith(prefix)) return -1;
        try {
            return Integer.parseInt(invoiceNo.substring(prefix.length()));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private SaleReceipt buildReceipt(Connection conn, Sale sale, BigDecimal change) throws SQLException {
        List<ReceiptLine> lines = new ArrayList<>();
        for (SaleItem item : saleItemRepo.findBySaleId(conn, sale.getSaleId())) {
            String name = productRepo.findById(conn, item.getProductId())
                    .map(Product::getProductName).orElse("Product #" + item.getProductId());
            lines.add(new ReceiptLine(name, item.getQuantity(), item.getUnitPrice(),
                    item.getDiscount(), item.getLineTotal()));
        }
        List<Payment> payments = paymentRepo.findBySaleId(conn, sale.getSaleId());
        Setting store = settingRepo.findAll(conn).stream().findFirst().orElse(null);
        return new SaleReceipt(sale, store, lines, payments, change);
    }
}
