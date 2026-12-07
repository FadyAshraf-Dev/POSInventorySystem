package org.example.posinventorysystem.controller;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.service.dto.CartLine;
import org.example.posinventorysystem.service.dto.ReturnableItem;
import org.example.posinventorysystem.navigation.Async;
import org.example.posinventorysystem.navigation.Ui;

import java.util.ArrayList;
import java.util.List;

/** "Return items" dialog: choose how many units of each product of an invoice to return, and why. */
public final class ReturnDialog {
    private ReturnDialog() { }

    /** Opens the dialog for the sale; {@code onDone} runs after a successful return. */
    public static void open(int saleId, String invoiceNo, Runnable onDone) {
        Async.run(() -> AppContext.get().returns.getReturnableItems(saleId), items -> show(saleId, invoiceNo, items, onDone));
    }

    private static void show(int saleId, String invoiceNo, List<ReturnableItem> items, Runnable onDone) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);
        grid.setPadding(new Insets(4, 0, 4, 0));
        String[] heads = {"Product", "Unit price", "Sold", "Returned", "Return now"};
        for (int i = 0; i < heads.length; i++) {
            Label h = new Label(heads[i]);
            h.setStyle("-fx-font-weight: bold;");
            grid.add(h, i, 0);
        }
        List<Spinner<Integer>> spinners = new ArrayList<>();
        int row = 1;
        for (ReturnableItem it : items) {
            grid.add(new Label(it.productName()), 0, row);
            grid.add(new Label(Ui.money(it.unitPrice())), 1, row);
            grid.add(new Label(String.valueOf(it.sold())), 2, row);
            grid.add(new Label(String.valueOf(it.returned())), 3, row);
            Spinner<Integer> sp = new Spinner<>(0, Math.max(0, it.remaining()), 0);
            sp.setEditable(true);
            sp.setPrefWidth(90);
            sp.setDisable(it.remaining() <= 0);
            spinners.add(sp);
            grid.add(sp, 4, row);
            row++;
        }

        TextField reason = new TextField();
        reason.setPromptText("Reason for the return (required)");
        Label error = new Label();
        error.setStyle("-fx-text-fill: #DC2626;");
        VBox box = new VBox(10, new Label("Choose the quantities that come back to the stock."), grid, reason, error);
        box.setAlignment(Pos.TOP_LEFT);

        ButtonType ok = new ButtonType("Return items", ButtonBar.ButtonData.OK_DONE);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(Navigator.stage());
        dialog.setTitle("Return items - " + invoiceNo);
        dialog.getDialogPane().setContent(box);
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        Button okButton = (Button) dialog.getDialogPane().lookupButton(ok);
        okButton.addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            e.consume();
            List<CartLine> lines = new ArrayList<>();
            for (int i = 0; i < items.size(); i++) {
                spinners.get(i).increment(0);                 // commits text typed in the spinner
                int q = spinners.get(i).getValue() == null ? 0 : spinners.get(i).getValue();
                if (q > 0) lines.add(new CartLine(items.get(i).productId(), q));
            }
            if (lines.isEmpty()) { error.setText("Choose at least one item to return."); return; }
            if (reason.getText().isBlank()) { error.setText("Enter a reason for the return."); return; }
            String returnReason = reason.getText().trim();
            okButton.setDisable(true);
            Async.runVoid(() -> AppContext.get().returns.returnItems(saleId, lines, returnReason), () -> {
                dialog.close();
                onDone.run();
            }, err -> {
                okButton.setDisable(false);
                error.setText(Ui.message(err));
            });
        });
        dialog.showAndWait();
    }
}
