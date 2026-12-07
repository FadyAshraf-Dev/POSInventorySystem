package org.example.posinventorysystem.controller;

import javafx.print.PrinterJob;
import javafx.scene.control.*;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.model.Payment;
import org.example.posinventorysystem.model.Setting;
import org.example.posinventorysystem.service.dto.ReceiptLine;
import org.example.posinventorysystem.service.dto.SaleReceipt;
import org.example.posinventorysystem.navigation.Ui;

import java.math.BigDecimal;

/** Shows (and prints) the receipt of a sale as monospaced text. */
public final class ReceiptDialog {
    private static final int WIDTH = 42;

    private ReceiptDialog() { }

    public static void show(SaleReceipt r) {
        TextArea area = new TextArea(build(r));
        area.setEditable(false);
        area.setFont(Font.font("Monospaced", 13));
        area.setPrefColumnCount(WIDTH + 2);
        area.setPrefRowCount(Math.min(30, area.getText().split("\n").length + 1));

        ButtonType print = new ButtonType("Print", ButtonBar.ButtonData.LEFT);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(Navigator.stage());
        dialog.setTitle("Receipt " + r.sale().getInvoiceNo());
        dialog.getDialogPane().setContent(area);
        dialog.getDialogPane().getButtonTypes().addAll(print, ButtonType.CLOSE);
        Button printButton = (Button) dialog.getDialogPane().lookupButton(print);
        printButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            e.consume();                       // keep the dialog open after printing
            print(area.getText());
        });
        dialog.showAndWait();
    }

    private static void print(String text) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            Ui.error("No printer is available on this computer.");
            return;
        }
        if (!job.showPrintDialog(Navigator.stage())) return;
        Text node = new Text(text);
        node.setFont(Font.font("Monospaced", 10));
        if (job.printPage(node)) job.endJob(); else Ui.error("Printing failed.");
    }

    public static String build(SaleReceipt r) {
        StringBuilder sb = new StringBuilder();
        Setting store = r.store();
        if (store != null) {
            sb.append(center(store.getStoreName())).append('\n');
            if (store.getStoreAddress() != null && !store.getStoreAddress().isBlank()) sb.append(center(store.getStoreAddress())).append('\n');
            if (store.getStorePhone() != null && !store.getStorePhone().isBlank()) sb.append(center("Tel: " + store.getStorePhone())).append('\n');
        }
        sb.append("=".repeat(WIDTH)).append('\n');
        sb.append("Invoice: ").append(r.sale().getInvoiceNo()).append('\n');
        sb.append("Date:    ").append(Ui.dateTime(r.sale().getSaleDate())).append('\n');
        sb.append("-".repeat(WIDTH)).append('\n');
        for (ReceiptLine l : r.lines()) {
            sb.append(l.productName()).append('\n');
            String left = "  " + l.quantity() + " x " + Ui.money(l.unitPrice());
            if (l.discount() != null && l.discount().signum() > 0) left += "  (-" + Ui.money(l.discount()) + ")";
            sb.append(pair(left, Ui.money(l.lineTotal()))).append('\n');
        }
        sb.append("-".repeat(WIDTH)).append('\n');
        sb.append(pair("Subtotal", Ui.money(r.sale().getSubtotal()))).append('\n');
        if (r.sale().getDiscount() != null && r.sale().getDiscount().signum() > 0) {
            sb.append(pair("Discount", "-" + Ui.money(r.sale().getDiscount()))).append('\n');
        }
        sb.append(pair("Tax", Ui.money(r.sale().getTax()))).append('\n');
        String cur = store != null && store.getCurrency() != null ? store.getCurrency() : "";
        sb.append(pair("TOTAL " + cur, Ui.money(r.sale().getTotal()))).append('\n');
        sb.append("-".repeat(WIDTH)).append('\n');
        for (Payment p : r.payments()) {
            sb.append(pair(Ui.capitalize(p.getMethod()), Ui.money(p.getAmount()))).append('\n');
        }
        if (r.change() != null && r.change().compareTo(BigDecimal.ZERO) > 0) {
            sb.append(pair("Change", Ui.money(r.change()))).append('\n');
        }
        sb.append("=".repeat(WIDTH)).append('\n');
        sb.append(center("Thank you!"));
        return sb.toString();
    }

    private static String pair(String left, String right) {
        int space = Math.max(1, WIDTH - left.length() - right.length());
        return left + " ".repeat(space) + right;
    }

    private static String center(String s) {
        if (s == null) return "";
        int pad = Math.max(0, (WIDTH - s.length()) / 2);
        return " ".repeat(pad) + s;
    }
}
