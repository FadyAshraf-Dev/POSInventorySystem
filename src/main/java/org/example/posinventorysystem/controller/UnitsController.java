package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.navigation.Navigator;
import org.example.posinventorysystem.navigation.View;
import org.example.posinventorysystem.model.Unit;
import org.example.posinventorysystem.navigation.*;

import java.util.List;
import java.util.Map;

/** Units page (admin): Piece, Pair, Box... and how many products use each one. */
public class UnitsController extends PageController {
    @FXML private Label unitsSubtitleLabel, unitCountLabel, pageInfoLabel;
    @FXML private Button addUnitButton, prevPageButton, nextPageButton;
    @FXML private TextField unitSearchField;
    @FXML private TableView<Unit> unitsTable;
    @FXML private TableColumn<Unit, String> unitIdCol, unitNameCol, productCountCol;
    @FXML private TableColumn<Unit, Unit> actionsCol;

    private Pager<Unit> pager;
    private List<Unit> all = List.of();
    private Map<Integer, Long> counts = Map.of();

    @FXML
    private void initialize() {
        setupChrome(View.UNITS);
        pager = new Pager<>(unitsTable, pageInfoLabel, prevPageButton, nextPageButton, "unit");

        Ui.textColumn(unitIdCol, u -> String.valueOf(u.getUnitId()));
        Ui.textColumn(unitNameCol, Unit::getUnitName);
        Ui.numberColumn(productCountCol, u -> String.valueOf(counts.getOrDefault(u.getUnitId(), 0L)));
        Ui.actionsColumn(actionsCol, u -> List.of(Ui.editButton(() -> openForm(u)), Ui.deleteButton(() -> delete(u))));

        addUnitButton.setOnAction(e -> openForm(null));
        unitSearchField.textProperty().addListener((o, a, b) -> applyFilter());
        reload();
    }

    private void reload() {
        record Data(List<Unit> units, Map<Integer, Long> counts) { }
        Async.run(() -> new Data(AppContext.get().units.getAll(), AppContext.get().lookup.countProductsByUnit()), d -> {
            all = d.units();
            counts = d.counts();
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = unitSearchField.getText() == null ? "" : unitSearchField.getText().trim().toLowerCase();
        List<Unit> shown = all.stream().filter(u -> t.isEmpty() || u.getUnitName().toLowerCase().contains(t)).toList();
        pager.setItems(shown);
        unitCountLabel.setText(Ui.plural(shown.size(), "unit"));
        unitsSubtitleLabel.setText("Units of measure used by your products (" + all.size() + " in total)");
    }

    private void openForm(Unit unit) {
        UnitFormController form = Navigator.openDialog(View.UNIT_FORM, Navigator.stage(),
                (UnitFormController c) -> c.setUnit(unit));
        if (form.isSaved()) reload();
    }

    private void delete(Unit u) {
        if (!Ui.confirm("Delete unit", "Delete the unit \"" + u.getUnitName() + "\"?")) return;
        Async.runVoid(() -> AppContext.get().units.delete(u.getUnitId()), this::reload);
    }
}
