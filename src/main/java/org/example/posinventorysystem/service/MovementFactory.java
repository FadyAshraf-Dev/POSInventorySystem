package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Movement;

import java.time.LocalDateTime;

public class MovementFactory {
    private MovementFactory() { }

    static Movement of(int productId, String type, int quantityChange,
                       Integer referenceId, String reason, int userId) {
        Movement m = new Movement();
        m.setProductId(productId);
        m.setMovementType(type);
        m.setQuantityChange(quantityChange);
        m.setReferenceId(referenceId);
        m.setReason(reason);
        m.setUserId(userId);
        m.setMovementDate(LocalDateTime.now());
        return m;
    }
}
