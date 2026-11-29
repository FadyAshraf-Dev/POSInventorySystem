package org.example.posinventorysystem.service.dto;

import org.example.posinventorysystem.model.Payment;
import org.example.posinventorysystem.model.Sale;
import org.example.posinventorysystem.model.Setting;

import java.math.BigDecimal;
import java.util.List;

/** Everything needed to print/show a receipt. store may be null if the setting table is empty. */
public record SaleReceipt(Sale sale, Setting store, List<ReceiptLine> lines,
                          List<Payment> payments, BigDecimal change) { }
