package org.example.posinventorysystem.service;

public class InsufficientStockException extends BusinessException {
    public InsufficientStockException(String productName, int requested) {
        super("Not enough stock for '" + productName + "' (requested " + requested + ").");
    }
}
