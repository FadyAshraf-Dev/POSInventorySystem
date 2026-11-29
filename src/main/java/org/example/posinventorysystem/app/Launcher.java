package org.example.posinventorysystem.app;

import javafx.application.Application;
import org.example.posinventorysystem.data.HikariDatabaseConfig;
import org.example.posinventorysystem.model.Product;
import org.example.posinventorysystem.service.*;
import org.example.posinventorysystem.service.dto.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Launcher {
    static final String USERNAME = "hana.m";        // <-- same cashier
    static final String PASSWORD = "cahier";
    static final String INVOICE_NO = "INV-2026-0001"; // <-- the invoice printed by BuyDemo

    public static void main(String[] args) {
        try {
            new AuthService().login(USERNAME, PASSWORD);
            SaleService sales = new SaleService();
            ReturnService returns = new ReturnService();

            int saleId = sales.getByInvoiceNo(INVOICE_NO)
                    .orElseThrow(() -> new BusinessException("Invoice not found: " + INVOICE_NO)).getSaleId();

            System.out.println("Before:");
            show(returns.getReturnableItems(saleId));

            List<CartLine> toReturn = new ArrayList<>();
            for (ReturnableItem r : returns.getReturnableItems(saleId)) {
                if (toReturn.size() < 2 && r.remaining() > 0) toReturn.add(new CartLine(r.productId(), 1, null));
            }
            returns.returnItems(saleId, toReturn, "Demo return");
            System.out.println("\nReturned 1 piece of each of " + toReturn.size() + " product(s).");

            System.out.println("\nAfter:");
            show(returns.getReturnableItems(saleId));
            System.out.println("\nNow check the DB: movement (type 'return'), product.quantity_in_stock, sale.status");
        } catch (Exception e) {
            System.out.println("ERROR: " + e.getMessage());
        } finally {
            HikariDatabaseConfig.shutdown();
        }
    }

    static void show(List<ReturnableItem> items) {
        for (ReturnableItem r : items) {
            System.out.println("  " + r.productName() + ": sold=" + r.sold() + " returned=" + r.returned() + " remaining=" + r.remaining());
        }
    }
}
