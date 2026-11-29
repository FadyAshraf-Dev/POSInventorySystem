package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.repo.MovementRepository;
import org.example.posinventorysystem.repo.ProductRepository;

import java.util.List;
import java.util.Optional;


public class ProductService {
    private final ProductRepository productRepo = new ProductRepository();
    private final MovementRepository movementRepo = new MovementRepository();

    public List<Product> getAll() {
        CurrentUser.requireAdmin();
        return productRepo.findAll();
    }


    public List<Product> search(String term) {
        CurrentUser.requireLogin();
        List<Product> found = (term == null || term.isBlank()) ? productRepo.findAll() : productRepo.search(term);
        return CurrentUser.isAdmin() ? found : found.stream().filter(Product::isActive).toList();
    }

    public Optional<Product> getByBarcode(String barcode) {
        CurrentUser.requireLogin();
        if (barcode == null || barcode.isBlank()) return Optional.empty();
        return productRepo.findByBarcode(barcode.trim()).filter(Product::isActive);
    }


    public int add(Product product) {
        CurrentUser.requireAdmin();
        Validator.validateProduct(product);
        int adminId = CurrentUser.getUser().getUserId();
        return ServiceTx.run(conn -> {
            Check.that(!productRepo.barcodeExists(conn, product.getBarcode(), null), "Barcode already exists.");
            int id = productRepo.insert(conn, product);
            if (product.getQuantityInStock() > 0) {
                movementRepo.insert(conn, MovementFactory.of(id, "opening_stock",
                        product.getQuantityInStock(), null, "Opening stock", adminId));
            }
            return id;
        });
    }


    public void update(Product product) {
        CurrentUser.requireAdmin();
        Validator.validateProduct(product);
        ServiceTx.run(conn -> {
            Product current = productRepo.findById(conn, product.getProductId())
                    .orElseThrow(() -> new BusinessException("Product not found."));
            Check.that(!productRepo.barcodeExists(conn, product.getBarcode(), product.getProductId()), "Barcode already exists.");
            product.setQuantityInStock(current.getQuantityInStock());//to prevent any adding quantity by update to can make movement
            return productRepo.update(conn, product);
        });
    }

    public void deactivate(int productId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> productRepo.setActive(conn, productId, false));
    }

    public void activate(int productId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> productRepo.setActive(conn, productId, true));
    }

    public void delete(int productId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> productRepo.softDelete(conn, productId));
    }

    public void restore(int productId){
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> productRepo.restore(conn, productId));
    }

    public List<Product> getLowStock() {
        CurrentUser.requireLogin();
        return productRepo.findLowStock();
    }
}
