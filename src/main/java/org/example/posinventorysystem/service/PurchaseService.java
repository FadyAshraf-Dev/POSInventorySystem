package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.model.Purchase;
import org.example.posinventorysystem.model.PurchaseItem;
import org.example.posinventorysystem.repo.*;
import org.example.posinventorysystem.service.dto.PurchaseLine;
import org.example.posinventorysystem.service.dto.PurchaseRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class PurchaseService {
    private static final DateTimeFormatter REF_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmssSSS");

    private final PurchaseRepository purchaseRepo = new PurchaseRepository();
    private final PurchaseItemRepository itemRepo = new PurchaseItemRepository();
    private final ProductRepository productRepo = new ProductRepository();
    private final SupplierRepository supplierRepo = new SupplierRepository();
    private final MovementRepository movementRepo = new MovementRepository();

    /** Reference number like PUR-20261128-063012345 (time-based, so it never repeats). */
    public String generateReferenceNo() {
        return "PUR-" + LocalDateTime.now().format(REF_FORMAT);
    }

    /** Saves the purchase and adds the stock. Returns the new purchase id. */
    public int createPurchase(PurchaseRequest req) {

        CurrentUser.requireAdmin();
        Check.that(req != null && !req.lines().isEmpty(), "Add at least one product to the purchase.");
        int adminId = CurrentUser.getUser().getUserId();

        return ServiceTx.run(conn -> {
            Check.that(supplierRepo.findById(conn, req.supplierId()).isPresent(), "Supplier not found.");

            BigDecimal total = BigDecimal.ZERO;
            for (PurchaseLine l : req.lines()) {
                Check.that(l.quantity() > 0, "Quantity must be greater than zero.");
                Check.that(l.unitCost() != null && l.unitCost().signum() >= 0, "Unit cost cannot be negative.");
                total = total.add(l.unitCost().multiply(BigDecimal.valueOf(l.quantity())));
            }
            // make purchase first
            Purchase purchase = new Purchase();
            purchase.setReferenceNo(generateReferenceNo());
            purchase.setPurchaseDate(LocalDateTime.now());
            purchase.setSupplierId(req.supplierId());
            purchase.setUserId(adminId);
            purchase.setTotal(total);
            purchase.setStatus("completed");
            int purchaseId = purchaseRepo.insert(conn, purchase);

            //make purchase lines second
            for (PurchaseLine l : req.lines()) {
                Product p = productRepo.findById(conn, l.productId())
                        .orElseThrow(() -> new BusinessException("Product not found: #" + l.productId()));
                PurchaseItem item = new PurchaseItem();
                item.setPurchaseId(purchaseId);
                item.setProductId(l.productId());
                item.setQuantity(l.quantity());
                item.setUnitCost(l.unitCost());
                item.setLineTotal(l.unitCost().multiply(BigDecimal.valueOf(l.quantity())));
                itemRepo.insert(conn, item);

                //update quantity product in stock third
                if (!productRepo.adjustStock(conn, l.productId(), l.quantity())) {
                    throw new BusinessException("Could not add stock for '" + p.getProductName() + "'.");
                }
                //finally make new movement for product to can trace it next
                movementRepo.insert(conn, MovementFactory.of(l.productId(), "purchase", l.quantity(),
                        purchaseId, "Purchase " + purchase.getReferenceNo(), adminId));
            }
            return purchaseId;
        });
    }

    public Purchase getById(int purchaseId) {
        CurrentUser.requireAdmin();
        return purchaseRepo.findById(purchaseId)
                .orElseThrow(() -> new BusinessException("Purchase not found."));
    }

    /** Both dates inclusive (the half-open conversion is done here, not in the UI). */
    public List<Purchase> getByDateRange(LocalDate from, LocalDate toInclusive) {
        CurrentUser.requireAdmin();
        Check.that(from != null && toInclusive != null, "Choose both dates.");
        return purchaseRepo.findByDateRange(from.atStartOfDay(), toInclusive.plusDays(1).atStartOfDay());
    }
}
