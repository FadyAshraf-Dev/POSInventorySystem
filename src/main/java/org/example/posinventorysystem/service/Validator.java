package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Category;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.service.dto.CartLine;
import org.example.posinventorysystem.service.dto.CheckoutRequest;

final class Validator {

    public static final int MIN_PASSWORD_LENGTH = 6;

    private Validator() { }

    public static void validatePassword(String password) {
        Check.that(password != null && password.length() >= MIN_PASSWORD_LENGTH,
                "Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
    }

    public static void validateCategory(Category category) {
        Check.that(category != null, "Category is required.");
        Check.that(category.getCategoryName() != null && !category.getCategoryName().isBlank(), "Category name is required.");
        category.setCategoryName(category.getCategoryName().trim());
    }

    public static void validateProduct(Product p) {
        Check.that(p != null, "Product is required.");
        Check.that(p.getProductName() != null && !p.getProductName().isBlank(), "Product name is required.");
        Check.that(p.getCategoryId() != null && p.getCategoryId() > 0, "Choose a category.");
        Check.that(p.getUnitId() != null && p.getUnitId() > 0, "Choose a unit.");
        Check.that(p.getCostPrice() != null && p.getCostPrice().signum() >= 0, "Cost price cannot be negative.");
        Check.that(p.getSellingPrice() != null && p.getSellingPrice().signum() >= 0, "Selling price cannot be negative.");
        Check.that(p.getQuantityInStock() != null && p.getQuantityInStock() >= 0, "Quantity cannot be negative.");
        Check.that(p.getReorderLevel() != null && p.getReorderLevel() >= 0, "Reorder level cannot be negative.");
        if (p.getBarcode() != null && p.getBarcode().isBlank()) p.setBarcode(null); // blank barcode = no barcode
    }

    public static void validatePerson(String name, String phone) {
        Check.that(name != null && !name.isBlank(), "Name is required.");
        if (phone != null && !phone.isBlank()) {
            Check.that(phone.trim().matches("[0-9+()\\-\\s]{7,20}"), "Phone number is not valid.");
        }
    }

    public static void validateSale(CheckoutRequest req) {
        Check.that(req != null && !req.lines().isEmpty(), "The cart is empty.");
        for (CartLine line : req.lines()) {
            Check.that(line.quantity() > 0, "Quantity must be greater than zero.");
            Check.that(line.discount().signum() >= 0, "Discount cannot be negative.");
        }
        Check.that(req.invoiceDiscount().signum() >= 0, "Invoice discount cannot be negative.");
    }
}
