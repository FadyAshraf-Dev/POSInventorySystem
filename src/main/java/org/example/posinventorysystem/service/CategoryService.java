package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.repo.CategoryRepository;

import java.util.List;


public class CategoryService {
    private final CategoryRepository categoryRepo = new CategoryRepository();

    public List<Category> getAll() {
        CurrentUser.requireLogin();
        return categoryRepo.findAll();
    }

    public List<Category> search(String term) {
        CurrentUser.requireLogin();
        return (term == null || term.isBlank()) ? categoryRepo.findAll() : categoryRepo.search(term);
    }

    public int add(Category category) {
        CurrentUser.requireAdmin();
        Validator.validateCategory(category);
        return ServiceTx.run(conn -> {
            Check.that(!nameTaken(conn, category.getCategoryName(), null), "A category with this name already exists.");
            return categoryRepo.insert(conn, category);
        });
    }

    public void update(Category category) {
        CurrentUser.requireAdmin();
        Validator.validateCategory(category);
        ServiceTx.run(conn -> {
            Check.that(!nameTaken(conn, category.getCategoryName(), category.getCategoryId()),
                    "A category with this name already exists.");
            return categoryRepo.update(conn, category);
        });
    }

    public void delete(int categoryId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> {
            Check.that(!categoryRepo.hasProducts(conn, categoryId), "This category still has products.");
            return categoryRepo.softDelete(conn, categoryId);
        });
    }
    public void restore(int categoryId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> {
            Check.that(!categoryRepo.hasProducts(conn, categoryId), "This category still has products.");
            return categoryRepo.restore(conn, categoryId);
        });
    }

    private boolean nameTaken(java.sql.Connection conn, String name, Integer excludeId) throws java.sql.SQLException {
        return categoryRepo.findAll(conn).stream().anyMatch(c ->
                c.getCategoryName().equalsIgnoreCase(name) && !c.getCategoryId().equals(excludeId));
    }
}
