# POS & Inventory System - طريقة التشغيل

## 1) قاعدة البيانات
شغّل MySQL ثم:
```
mysql -u root -p -e "CREATE DATABASE posinventorysystem CHARACTER SET utf8mb4"
mysql -u root -p posinventorysystem < database/pos_inventory_schema.sql
mysql -u root -p posinventorysystem < database/pos_inventory_seed.sql
```
بيانات الاتصال في `data/HikariDatabaseConfig.java` (root / asdasd على localhost:3306) - غيّرها لو مختلفة.

## 2) التشغيل
```
mvn javafx:run
```
(أو شغّل `org.example.posinventorysystem.app.Launcher` من IntelliJ)

## 3) الدخول (الـ seed اتعدّل وفيه باسوردات شغالة)
| User | Password | Role |
|------|----------|------|
| fady.admin | admin123 | Admin |
| hana.m | cashier123 | Cashier |
| youssef.t | cashier123 | Cashier |

## هيكل الربط
FXML (fx:controller) -> controller/*Controller -> app/AppContext -> service/* -> repo/* -> MySQL
- `app/Navigator` : فتح الشاشات والـ dialogs
- `app/AppContext` : كل الـ services في مكان واحد
- `ui/` : Async (الـ DB بره الـ UI thread)، Pager، Ui helpers
- `service/UnitService` و `service/LookupService` : اتضافوا للحاجات الناقصة (الوحدات، أسماء العملاء/الموردين، تفاصيل الفواتير)
