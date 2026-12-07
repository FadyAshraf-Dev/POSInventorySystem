package org.example.posinventorysystem.navigation;

/** Every screen and dialog of the app: its FXML file and the title shown in the top bar / window. */
public enum View {
    LOGIN("Login.fxml", "Sign in"),

    DASHBOARD("Dashboard.fxml", "Dashboard"),
    NEW_SALE("NewSale.fxml", "POS / New Sale"),
    SALES("Sales.fxml", "Sales History"),
    SALE_DETAILS("SaleDetails.fxml", "Sale Details"),
    RETURNS("Returns.fxml", "Returns"),
    CUSTOMERS("Customers.fxml", "Customers"),

    PRODUCTS("Products.fxml", "Products"),
    CATEGORIES("Categories.fxml", "Categories"),
    UNITS("Units.fxml", "Units"),
    INVENTORY("Inventory.fxml", "Inventory"),
    PURCHASES("Purchases.fxml", "Purchases"),
    NEW_PURCHASE("NewPurchase.fxml", "New Purchase"),
    PURCHASE_DETAILS("PurchaseDetails.fxml", "Purchase Details"),
    SUPPLIERS("Suppliers.fxml", "Suppliers"),

    REPORTS("Reports.fxml", "Reports"),
    USERS("Users.fxml", "Users"),
    SETTINGS("Setting.fxml", "Settings"),

    // dialogs
    PRODUCT_FORM("ProductForm.fxml", "Product"),
    CATEGORY_FORM("CategoryForm.fxml", "Category"),
    UNIT_FORM("UnitForm.fxml", "Unit"),
    CUSTOMER_FORM("CustomerForm.fxml", "Customer"),
    SUPPLIER_FORM("SupplierForm.fxml", "Supplier"),
    USER_FORM("UserForm.fxml", "User");

    private static final String BASE = "/org/example/posinventorysystem/";

    private final String file;
    private final String title;

    View(String file, String title) {
        this.file = file;
        this.title = title;
    }

    public String path() {
        return BASE + file;
    }

    public String title() {
        return title;
    }
}
