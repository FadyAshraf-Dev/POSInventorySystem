package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Setting;
import org.example.posinventorysystem.repo.SettingRepository;

import java.math.BigDecimal;

public class SettingService {
    private final SettingRepository settingRepo = new SettingRepository();

    public Setting get() {
        CurrentUser.requireLogin();
        return settingRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new BusinessException("Store settings are missing. Ask the administrator to set them."));
    }

    public void save(Setting setting) {
        CurrentUser.requireAdmin();
        Check.that(setting != null, "Settings are required.");
        Check.that(setting.getStoreName() != null && !setting.getStoreName().isBlank(), "Store name is required.");
        Check.that(setting.getCurrency() != null && !setting.getCurrency().isBlank(), "Currency is required.");
        Check.that(setting.getTaxRate() != null && setting.getTaxRate().signum() >= 0
                        && setting.getTaxRate().compareTo(BigDecimal.valueOf(100)) <= 0,
                "Tax rate must be between 0 and 100.");

        ServiceTx.run(conn -> {
            if (setting.getSettingId() == null) {
                return settingRepo.insert(conn, setting);
            }
            return settingRepo.update(conn, setting);
        });
    }
}
