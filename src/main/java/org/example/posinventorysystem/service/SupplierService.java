package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Supplier;
import org.example.posinventorysystem.repo.SupplierRepository;

import java.util.List;

//just deel with admin only
public class SupplierService {
    private final SupplierRepository supplierRepo = new SupplierRepository();

    public List<Supplier> search(String term) {
        CurrentUser.requireAdmin();
        return (term == null || term.isBlank()) ? supplierRepo.findAll() : supplierRepo.search(term.trim());
    }

    public int add(Supplier supplier) {
        CurrentUser.requireAdmin();
        Check.that(supplier != null, "Supplier is required.");
        Validator.validatePerson(supplier.getSupplierName(), supplier.getPhone());
        return ServiceTx.run(conn -> supplierRepo.insert(conn, supplier));
    }

    public void update(Supplier supplier) {
        CurrentUser.requireAdmin();
        Check.that(supplier != null, "Supplier is required.");
        Validator.validatePerson(supplier.getSupplierName(), supplier.getPhone());
        ServiceTx.run(conn -> supplierRepo.update(conn, supplier));
    }

    public void delete(int supplierId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> supplierRepo.softDelete(conn, supplierId));
    }
}
