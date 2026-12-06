package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Unit;
import org.example.posinventorysystem.repo.ProductRepository;
import org.example.posinventorysystem.repo.UnitRepository;

import java.util.List;

/**
 * Units of measure (Piece, Pair, Box...). The project had a UnitRepository but no service for it,
 * so the Units screen and the product form talk to this class.
 * Reading needs a login; changing needs the administrator (same rule as CategoryService).
 */
public class UnitService {
    private final UnitRepository unitRepo = new UnitRepository();
    private final ProductRepository productRepo = new ProductRepository();

    public List<Unit> getAll() {
        CurrentUser.requireLogin();
        return unitRepo.findAll();
    }

    public List<Unit> search(String term) {
        List<Unit> all = getAll();
        if (term == null || term.isBlank()) return all;
        String t = term.trim().toLowerCase();
        return all.stream().filter(u -> u.getUnitName() != null && u.getUnitName().toLowerCase().contains(t)).toList();
    }

    public int add(Unit unit) {
        CurrentUser.requireAdmin();
        validate(unit);
        return ServiceTx.run(conn -> {
            Check.that(!nameTaken(conn, unit.getUnitName(), null), "A unit with this name already exists.");
            return unitRepo.insert(conn, unit);
        });
    }

    public void update(Unit unit) {
        CurrentUser.requireAdmin();
        validate(unit);
        ServiceTx.run(conn -> {
            Check.that(!nameTaken(conn, unit.getUnitName(), unit.getUnitId()), "A unit with this name already exists.");
            return unitRepo.update(conn, unit);
        });
    }

    public void delete(int unitId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> {
            boolean used = productRepo.findAll(conn).stream()
                    .anyMatch(p -> p.getUnitId() != null && p.getUnitId() == unitId);
            Check.that(!used, "This unit still has products.");
            return unitRepo.softDelete(conn, unitId);
        });
    }

    private static void validate(Unit unit) {
        Check.that(unit != null, "Unit is required.");
        Check.that(unit.getUnitName() != null && !unit.getUnitName().isBlank(), "Unit name is required.");
        unit.setUnitName(unit.getUnitName().trim());
    }

    private boolean nameTaken(java.sql.Connection conn, String name, Integer excludeId) throws java.sql.SQLException {
        return unitRepo.findAll(conn).stream().anyMatch(u ->
                u.getUnitName().equalsIgnoreCase(name) && !u.getUnitId().equals(excludeId));
    }
}
