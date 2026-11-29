package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;

/** One line in the cashier's cart. The price is NOT sent from the UI: the service reads it from the DB. */
public record CartLine(int productId, int quantity, BigDecimal discount) {
    public CartLine {
        if (discount == null) discount = BigDecimal.ZERO;
    }

    public CartLine(int productId, int quantity) {
        this(productId, quantity, BigDecimal.ZERO);
    }
}
