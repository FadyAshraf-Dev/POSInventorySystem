package org.example.posinventorysystem.service.dto;

import java.util.List;

public record PurchaseRequest(int supplierId, List<PurchaseLine> lines) {
    public PurchaseRequest {
        if (lines == null) lines = List.of();
    }
}

