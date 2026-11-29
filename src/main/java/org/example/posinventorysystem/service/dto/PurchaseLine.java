package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;

public record PurchaseLine(int productId, int quantity, BigDecimal unitCost) { }

