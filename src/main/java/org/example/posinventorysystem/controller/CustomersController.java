package org.example.posinventorysystem.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import org.example.posinventorysystem.app.AppContext;
import org.example.posinventorysystem.app.Navigator;
import org.example.posinventorysystem.app.View;
import org.example.posinventorysystem.model.Customer;
import org.example.posinventorysystem.service.CurrentUser;
import org.example.posinventorysystem.ui.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Customers page. Any logged-in user can add / edit customers; only the administrator can delete.
 * Status is derived from deleted_at: the service only returns the active customers, so "Inactive" is 0.
 */
public class CustomersController extends PageController {
    @FXML private Label customersSubtitleLabel, totalCustomersValue, activeCustomersValue, inactiveCustomersValue,
            customerCountLabel, pageInfoLabel;
    @FXML private Button addCustomerButton, clearFiltersButton, prevPageButton, nextPageButton;
    @FXML private TextField customerSearchField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private TableView<Customer> customersTable;
    @FXML private TableColumn<Customer, String> customerIdCol, customerNameCol, phoneCol, addressCol;
    @FXML private TableColumn<Customer, Customer> statusCol, actionsCol;

    private Pager<Customer> pager;
    private List<Customer> all = List.of();

    @FXML
    private void initialize() {
        setupChrome(View.CUSTOMERS);
        pager = new Pager<>(customersTable, pageInfoLabel, prevPageButton, nextPageButton, "customer");

        Ui.textColumn(customerIdCol, c -> String.valueOf(c.getCustomerId()));
        Ui.textColumn(customerNameCol, Customer::getCustomerName);
        Ui.textColumn(phoneCol, c -> Ui.orDash(c.getPhone()));
        Ui.textColumn(addressCol, c -> Ui.orDash(c.getAddress()));
        Ui.badgeColumn(statusCol, c -> "Active", c -> "badge-green");
        Ui.actionsColumn(actionsCol, c -> {
            List<Node> buttons = new ArrayList<>();
            buttons.add(Ui.viewButton(() -> openForm(c, FormMode.VIEW)));
            buttons.add(Ui.editButton(() -> openForm(c, FormMode.EDIT)));
            if (CurrentUser.isAdmin()) buttons.add(Ui.deleteButton(() -> delete(c)));
            return buttons;
        });

        Ui.fillFilter(statusFilterCombo, "All statuses", List.of("Active", "Inactive"));
        statusFilterCombo.valueProperty().addListener((o, a, b) -> applyFilter());
        customerSearchField.textProperty().addListener((o, a, b) -> applyFilter());
        clearFiltersButton.setOnAction(e -> {
            customerSearchField.clear();
            statusFilterCombo.getSelectionModel().select(0);
        });
        addCustomerButton.setOnAction(e -> openForm(null, FormMode.ADD));
        reload();
    }

    private void reload() {
        Async.run(() -> AppContext.get().customers.search(null), list -> {
            all = list;
            totalCustomersValue.setText(String.valueOf(list.size()));
            activeCustomersValue.setText(String.valueOf(list.size()));
            inactiveCustomersValue.setText("0");
            customersSubtitleLabel.setText("Manage your customers and their information.");
            applyFilter();
        });
    }

    private void applyFilter() {
        String t = customerSearchField.getText() == null ? "" : customerSearchField.getText().trim().toLowerCase();
        String status = statusFilterCombo.getValue();
        List<Customer> shown = all.stream()
                .filter(c -> t.isEmpty()
                        || c.getCustomerName().toLowerCase().contains(t)
                        || (c.getPhone() != null && c.getPhone().toLowerCase().contains(t)))
                .filter(c -> !"Inactive".equals(status))
                .toList();
        pager.setItems(shown);
        customerCountLabel.setText(Ui.plural(shown.size(), "customer"));
    }

    private void openForm(Customer customer, FormMode mode) {
        CustomerFormController form = Navigator.openDialog(View.CUSTOMER_FORM, Navigator.stage(),
                (CustomerFormController c) -> c.setCustomer(customer, mode));
        if (form.isSaved()) reload();
    }

    private void delete(Customer c) {
        if (!Ui.confirm("Delete customer", "Delete the customer \"" + c.getCustomerName() + "\"?")) return;
        Async.runVoid(() -> AppContext.get().customers.delete(c.getCustomerId()), this::reload);
    }
}
