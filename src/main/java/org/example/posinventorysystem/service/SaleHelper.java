package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.*;
import org.example.posinventorysystem.repo.*;
import org.example.posinventorysystem.service.dto.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Shared pieces used by both SaleService (selling) and ReturnService (returning). Not for the UI. */
final class SaleHelper {
    static final String COMPLETED = "completed";
    static final String REFUNDED = "refunded";

    private final ProductRepository productRepo = new ProductRepository();
    private final SaleRepository saleRepo = new SaleRepository();
    private final SaleItemRepository saleItemRepo = new SaleItemRepository();
    private final PaymentRepository paymentRepo = new PaymentRepository();
    private final MovementRepository movementRepo = new MovementRepository();
    private final SettingRepository settingRepo = new SettingRepository();

    Sale requireSale(Connection conn, int saleId) throws SQLException {
        return saleRepo.findById(conn, saleId).orElseThrow(() -> new BusinessException("Sale not found."));
    }

    List<SaleItem> itemsOf(Connection conn, int saleId) throws SQLException {
        return saleItemRepo.findBySaleId(conn, saleId);
    }


    boolean moveStock(Connection conn, int productId, int delta, String type,
                      int saleId, String note, int userId) throws SQLException {
        if (!productRepo.adjustStock(conn, productId, delta)) return false;
        movementRepo.insert(conn, MovementFactory.of(productId, type, delta, saleId, note, userId));
        return true;
    }

    SaleReceipt buildReceipt(Connection conn, Sale sale, BigDecimal change) throws SQLException {
        List<ReceiptLine> lines = new ArrayList<>();
        for (SaleItem item : itemsOf(conn, sale.getSaleId())) {
            String name = productName(conn, item.getProductId());
            lines.add(new ReceiptLine(name, item.getQuantity(), item.getUnitPrice(),
                    item.getDiscount(), item.getLineTotal()));
        }
        List<Payment> payments = paymentRepo.findBySaleId(conn, sale.getSaleId());
        Setting store = settingRepo.findAll(conn).stream().findFirst().orElse(null);
        return new SaleReceipt(sale, store, lines, payments, change);
    }

    String productName(Connection conn, int productId) throws SQLException {
        return productRepo.findById(conn, productId).map(Product::getProductName).orElse("Product #" + productId);
    }
}
