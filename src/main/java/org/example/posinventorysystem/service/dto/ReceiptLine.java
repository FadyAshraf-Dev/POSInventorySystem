package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;

public record ReceiptLine(String productName, int quantity, BigDecimal unitPrice,
                          BigDecimal discount, BigDecimal lineTotal) { }
