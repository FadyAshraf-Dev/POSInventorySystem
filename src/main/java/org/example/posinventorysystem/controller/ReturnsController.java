package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.service.LookupService.ReturnRow;
import org.example.posinventorysystem.navigation.*;

import java.time.LocalDate;
import java.util.List;

/** Returns page: read-only list of the stock movements of type 'return'. Returns are made from Sales History. */
public class ReturnsController extends PageController {
    @FXML private Label returnsSubtitleLabel, totalReturnTransactionsValue, totalUnitsReturnedValue, productsReturnedValue,
            salesInvoicesAffectedValue, returnsCountLabel;
    @FXML private TextField returnsSearchField;
    @FXML private DatePicker returnDatePicker;
    @FXML private Button refreshButton;
    @FXML private TableView<ReturnRow> returnsTable;
    @FXML private TableColumn<ReturnRow, String> movementIdCol, productCol, barcodeCol, referenceIdCol,
            quantityReturnedCol, reasonCol, userCol, movementDateCol;

    private List<ReturnRow> all = List.of();

    @FXML
    private void initialize() {
        setupChrome(View.RETURNS);
        Ui.textColumn(movementIdCol, r -> String.valueOf(r.movement().getMovementId()));
        Ui.textColumn(productCol, ReturnRow::productName);
        Ui.textColumn(barcodeCol, r -> Ui.orDash(r.barcode()));
        Ui.textColumn(referenceIdCol, r -> String.valueOf(r.movement().getReferenceId()));
        Ui.numberColumn(quantityReturnedCol, r -> String.valueOf(r.movement().getQuantityChange()));
        Ui.textColumn(reasonCol, r -> Ui.orDash(r.movement().getReason()));
        Ui.textColumn(userCol, ReturnRow::userName);
        Ui.textColumn(movementDateCol, r -> Ui.dateTime(r.movement().getMovementDate()));

        returnsSearchField.textProperty().addListener((o, a, b) -> applyFilter());
        returnDatePicker.valueProperty().addListener((o, a, b) -> applyFilter());
        refreshButton.setOnAction(e -> reload());
        reload();
    }

    private void reload() {
        Async.run(() -> AppContext.get().lookup.getReturns(), rows -> {
            all = rows;
            returnsSubtitleLabel.setText("Items that came back to the stock (make a return from Sales History)");
            totalReturnTransactionsValue.setText(String.valueOf(rows.size()));
            totalUnitsReturnedValue.setText(String.valueOf(rows.stream().mapToInt(r -> r.movement().getQuantityChange()).sum()));
            productsReturnedValue.setText(String.valueOf(rows.stream().map(r -> r.movement().getProductId()).distinct().count()));
            salesInvoicesAffectedValue.setText(String.valueOf(rows.stream().map(r -> r.movement().getReferenceId()).distinct().count()));
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = returnsSearchField.getText() == null ? "" : returnsSearchField.getText().trim().toLowerCase();
        LocalDate day = returnDatePicker.getValue();
        List<ReturnRow> shown = all.stream()
                .filter(r -> t.isEmpty() || r.productName().toLowerCase().contains(t)
                        || (r.barcode() != null && r.barcode().toLowerCase().contains(t))
                        || String.valueOf(r.movement().getReferenceId()).equals(t))
                .filter(r -> day == null || (r.movement().getMovementDate() != null
                        && r.movement().getMovementDate().toLocalDate().equals(day)))
                .toList();
        returnsTable.getItems().setAll(shown);
        returnsCountLabel.setText(Ui.plural(shown.size(), "return"));
    }
}
