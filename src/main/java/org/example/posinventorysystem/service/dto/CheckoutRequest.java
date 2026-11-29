package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;
import java.util.List;

/** Everything the cashier screen sends when pressing Pay (or Hold: payments are ignored). */
public record CheckoutRequest(Integer customerId,
                              BigDecimal invoiceDiscount,
                              List<CartLine> lines,
                              List<PaymentLine> payments) {
    public CheckoutRequest {
        if (invoiceDiscount == null) invoiceDiscount = BigDecimal.ZERO;
        if (lines == null) lines = List.of();
        if (payments == null) payments = List.of();
    }
}

