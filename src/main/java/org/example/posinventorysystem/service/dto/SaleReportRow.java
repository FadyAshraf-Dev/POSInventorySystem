package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One line of the sales report table. paymentMethods is e.g. "cash" or "card, cash". */
public record SaleReportRow(String invoiceNo, LocalDateTime date, String cashierName, String customerName,
                            BigDecimal total, String status, String paymentMethods) { }
