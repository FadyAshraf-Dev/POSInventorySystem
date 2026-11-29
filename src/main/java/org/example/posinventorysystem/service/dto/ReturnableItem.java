package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;

/** One line of the "Return items" screen: what was sold, what is already back, what can still be returned. */
public record ReturnableItem(int productId, String productName, BigDecimal unitPrice,
                             int sold, int returned, int remaining) { }
