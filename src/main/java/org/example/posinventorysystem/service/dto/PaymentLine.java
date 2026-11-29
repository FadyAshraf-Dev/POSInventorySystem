package org.example.posinventorysystem.service.dto;

import java.math.BigDecimal;

/** method: cash | card | mobile | other. amount = what the customer handed over for this method. */
public record PaymentLine(String method, BigDecimal amount) { }

