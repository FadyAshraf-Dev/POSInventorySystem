package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;

/** Live totals for the POS screen (see SaleService.calculate). */
public record SaleTotals(BigDecimal subtotal, BigDecimal discount, BigDecimal tax, BigDecimal total) { }
