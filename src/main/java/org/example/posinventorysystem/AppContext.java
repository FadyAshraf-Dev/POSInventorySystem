package org.example.posinventorysystem.app;

import org.example.posinventorysystem.model.Setting;
import org.example.posinventorysystem.service.*;

import java.math.BigDecimal;

/**
 * One place that owns every service object, so controllers never call "new XService()" themselves.
 * Controllers (presentation) -> AppContext -> services (business) -> repositories (data).
 */
public final class AppContext {
    private static final AppContext INSTANCE = new AppContext();

    public final AuthService auth = new AuthService();
    public final UserService users = new UserService();
    public final CategoryService categories = new CategoryService();
    public final UnitService units = new UnitService();
    public final ProductService products = new ProductService();
    public final InventoryService inventory = new InventoryService();
    public final CustomerService customers = new CustomerService();
    public final SupplierService suppliers = new SupplierService();
    public final PurchaseService purchases = new PurchaseService();
    public final SaleService sales = new SaleService();
    public final ReturnService returns = new ReturnService();
    public final ReportService reports = new ReportService();
    public final SettingService settings = new SettingService();
    public final LookupService lookup = new LookupService();

    private volatile Setting setting;

    private AppContext() { }

    public static AppContext get() {
        return INSTANCE;
    }

    /** Loads the store settings (currency, tax rate...) once after login. Safe to call again after saving them. */
    public void reloadSettings() {
        try {
            setting = settings.get();
        } catch (RuntimeException e) {
            // Missing settings must not block the app: the screens fall back to defaults.
            setting = null;
        }
    }

    public void clearSettings() {
        setting = null;
    }

    public Setting setting() {
        return setting;
    }

    public String currency() {
        Setting s = setting;
        return (s == null || s.getCurrency() == null || s.getCurrency().isBlank()) ? "EGP" : s.getCurrency();
    }

    public BigDecimal taxRate() {
        Setting s = setting;
        return (s == null || s.getTaxRate() == null) ? BigDecimal.ZERO : s.getTaxRate();
    }

    public String storeName() {
        Setting s = setting;
        return (s == null || s.getStoreName() == null || s.getStoreName().isBlank()) ? "POS & Inventory" : s.getStoreName();
    }
}
