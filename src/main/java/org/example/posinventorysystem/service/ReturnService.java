package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.*;
import org.example.posinventorysystem.repo.*;
import org.example.posinventorysystem.service.dto.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.*;

/**
 * Returns (any logged-in user, normally the cashier): any items of a completed invoice, by quantity, as many times as needed,
 * or the whole remaining invoice at once.
 * NOTE: payments are an insert-only ledger, so the money paid back is not recorded.
 */
public class ReturnService {
    private final SaleHelper helper = new SaleHelper();
    private final SaleRepository saleRepo = new SaleRepository();
    private final MovementRepository movementRepo = new MovementRepository();

    /** For the "Return items" screen: each product of the sale with how many can still be returned. */
    public List<ReturnableItem> getReturnableItems(int saleId) {
        CurrentUser.requireLogin();
        return ServiceTx.run(conn -> returnables(conn, helper.requireSale(conn, saleId)));
    }

    /** Returns some items (productId + quantity of each CartLine; discount is ignored). */
    public void returnItems(int saleId, List<CartLine> items, String reason) {
        CurrentUser.requireLogin();
        Check.that(items != null && !items.isEmpty(), "Choose the items to return.");
        Check.that(reason != null && !reason.isBlank(), "Enter a reason for the return.");
        int userId = CurrentUser.getUser().getUserId();

        ServiceTx.run(conn -> {
            Sale sale = helper.requireSale(conn, saleId);
            Check.that(SaleHelper.COMPLETED.equals(sale.getStatus()), "Only completed sales can be returned.");
            Map<Integer, Integer> wanted = new LinkedHashMap<>();
            for (CartLine l : items) {
                Check.that(l.quantity() > 0, "Quantity must be greater than zero.");
                wanted.merge(l.productId(), l.quantity(), Integer::sum);
            }
            applyReturn(conn, sale, wanted, "Return", reason.trim(), userId);
            return null;
        });
    }

    /** Returns everything of the invoice that is still not returned; the sale becomes 'refunded'. */
    public void refund(int saleId, String reason) {
        CurrentUser.requireLogin();
        Check.that(reason != null && !reason.isBlank(), "Enter a reason for the refund.");
        int userId = CurrentUser.getUser().getUserId();

        ServiceTx.run(conn -> {
            Sale sale = helper.requireSale(conn, saleId);
            Check.that(SaleHelper.COMPLETED.equals(sale.getStatus()), "Only completed sales can be refunded.");
            Map<Integer, Integer> wanted = new LinkedHashMap<>();
            for (ReturnableItem r : returnables(conn, sale)) {
                if (r.remaining() > 0) wanted.put(r.productId(), r.remaining());
            }
            applyReturn(conn, sale, wanted, "Refund", reason.trim(), userId);
            return null;
        });
    }

    // ---------------------------------------------------------------------

    /** Checks every requested quantity, puts the stock back, and closes the sale when all is back. */
    private void applyReturn(Connection conn, Sale sale, Map<Integer, Integer> wanted,
                             String label, String reason, int userId) throws SQLException {
        Map<Integer, ReturnableItem> byProduct = new HashMap<>();
        for (ReturnableItem r : returnables(conn, sale)) byProduct.put(r.productId(), r);

        boolean anythingLeft = byProduct.values().stream().anyMatch(r -> r.remaining() > 0);
        Check.that(anythingLeft, "Everything in this sale was already returned.");

        for (Map.Entry<Integer, Integer> e : wanted.entrySet()) {
            ReturnableItem r = byProduct.get(e.getKey());
            Check.that(r != null, "Product #" + e.getKey() + " is not part of this sale.");
            Check.that(e.getValue() <= r.remaining(), "Cannot return " + e.getValue() + " of '"
                    + r.productName() + "' (only " + r.remaining() + " left to return).");
            if (!helper.moveStock(conn, e.getKey(), e.getValue(), "return", sale.getSaleId(),
                    label + " " + sale.getInvoiceNo() + ": " + reason, userId)) {
                throw new BusinessException("Cannot return stock: '" + r.productName()
                        + "' was deleted. Restore the product first.");
            }
        }

        boolean allBack = byProduct.values().stream()
                .allMatch(r -> r.remaining() - wanted.getOrDefault(r.productId(), 0) == 0);
        if (allBack) {
            sale.setStatus(SaleHelper.REFUNDED);
            saleRepo.update(conn, sale);
        }
    }

    /** sold (from the invoice) minus returned (from the 'return' rows of the stock ledger). */
    private List<ReturnableItem> returnables(Connection conn, Sale sale) throws SQLException {
        Map<Integer, Integer> sold = new LinkedHashMap<>();
        Map<Integer, BigDecimal> prices = new HashMap<>();
        for (SaleItem item : helper.itemsOf(conn, sale.getSaleId())) {
            sold.merge(item.getProductId(), item.getQuantity(), Integer::sum);
            prices.putIfAbsent(item.getProductId(), item.getUnitPrice());
        }
        List<ReturnableItem> result = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : sold.entrySet()) {
            int returned = 0;
            for (Movement m : movementRepo.findByProductId(conn, e.getKey())) {
                if ("return".equals(m.getMovementType()) && Integer.valueOf(sale.getSaleId()).equals(m.getReferenceId())) {
                    returned += m.getQuantityChange();
                }
            }
            result.add(new ReturnableItem(e.getKey(), helper.productName(conn, e.getKey()), prices.get(e.getKey()),
                    e.getValue(), returned, e.getValue() - returned));
        }
        return result;
    }
}
