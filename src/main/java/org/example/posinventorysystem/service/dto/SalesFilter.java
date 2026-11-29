package org.example.posinventorysystem.service.dto;

import java.time.LocalDate;

/** Filter for the sales report. from/to are inclusive dates; cashierId, paymentMethod and status are optional (null = all). */
public record SalesFilter(LocalDate from, LocalDate to, Integer cashierId, String paymentMethod, String status) {
    public SalesFilter(LocalDate from, LocalDate to) {
        this(from, to, null, null, "completed");
    }
}
