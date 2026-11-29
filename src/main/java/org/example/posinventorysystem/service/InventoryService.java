package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Movement;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.repo.MovementRepository;
import org.example.posinventorysystem.repo.ProductRepository;

import java.util.List;

public class InventoryService {
    private final ProductRepository productRepo = new ProductRepository();
    private final MovementRepository movementRepo = new MovementRepository();

    /**
     * Manual correction (damage, loss, recount). change > 0 adds stock, change < 0 removes it.
     * A reason is mandatory and the stock change + its ledger row commit together.
     */
    public void adjustStock(int productId, int change, String reason) {
        CurrentUser.requireAdmin();
        Check.that(change != 0, "Adjustment cannot be zero.");
        Check.that(reason != null && !reason.isBlank(), "Enter a reason for the adjustment.");
        int adminId = CurrentUser.getUser().getUserId();

        ServiceTx.run(conn -> {
            Product p = productRepo.findById(conn, productId)
                    .orElseThrow(() -> new BusinessException("Product not found."));
            if (!productRepo.adjustStock(conn, productId, change)) {
                throw new InsufficientStockException(p.getProductName(), -change);
            }
            movementRepo.insert(conn, MovementFactory.of(productId, "adjustment", change, null, reason.trim(), adminId));
            return null;
        });
    }

    public List<Product> getLowStockAlerts() {
        CurrentUser.requireLogin();
        return productRepo.findLowStock();
    }

    public List<Movement> getMovements(int productId) {
        CurrentUser.requireAdmin();
        return movementRepo.findByProductId(productId);
    }

    public List<Movement> getAllMovements()
    {
        CurrentUser.requireAdmin();
        return movementRepo.findAll();
    }
}
