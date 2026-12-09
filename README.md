<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/branding/stockline-logo-dark.svg">
  <img src="docs/branding/stockline-logo.svg" alt="Stockline" height="64">
</picture>

**Point of sale and inventory, simplified.**

Stockline is a desktop Point-of-Sale and Inventory Management application built with JavaFX and MySQL, following a clean layered architecture.

![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)
![JavaFX](https://img.shields.io/badge/JavaFX-21-blue?logo=java&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-5.7%2B-4479A1?logo=mysql&logoColor=white)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-green)

[Features](#-features) • [Screenshots](#-screenshots) • [Tech Stack](#%EF%B8%8F-tech-stack) • [Getting Started](#-getting-started)

</div>

---

## 📋 Table of Contents

- [Demo](#-demo)
- [Features](#-features)
- [Screenshots](#-screenshots)
- [Tech Stack](#%EF%B8%8F-tech-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [License](#-license)

## 🎬 Demo

![Demo of a full sale flow](docs/screenshots/demo.gif)

*A complete sale, from cart to receipt printing, start to finish.*

## ✨ Features

| | |
|---|---|
| 🛍️ **Sales (POS)** | Cashier selling screen, cart, checkout, printed receipts |
| ↩️ **Returns/Refunds** | Return dialogs tied to original sale items |
| 📦 **Purchases** | Supplier purchase orders and purchase details |
| 📊 **Inventory** | Products, categories, units, stock movements |
| 👥 **Customers & Suppliers** | Full CRUD management |
| 🔐 **Users & Roles** | Authentication, role-based access control |
| 📈 **Reports & Dashboard** | Sales reporting, revenue & profit breakdowns |
| ⚙️ **Settings** | Store name, currency, tax rate, contact info |

## 📸 Screenshots

**Login**
![Login screen](docs/screenshots/login.png)

**Dashboard**
![Dashboard](docs/screenshots/dashboard.png)

**Inventory**
![Inventory](docs/screenshots/inventory.png)

**New Sale — Add products & Payment**
![New Sale](docs/screenshots/new-sale.png)

**Reports & Analytics**
![Reports](docs/screenshots/reports.png)

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| UI | JavaFX 21 (FXML + CSS) |
| Language | Java 21 |
| Database | MySQL (via HikariCP connection pooling) |
| Build | Maven (`javafx-maven-plugin`) |

## 📁 Project Structure

```
src/main/java/org/example/posinventorysystem/
├── app/          # Entry point, AppContext (service locator)
├── controller/   # JavaFX controllers (one per FXML view)
├── data/         # JDBC executor, Hikari config, row mappers
├── model/        # Domain entities
├── navigation/   # View/Navigator/Pager helpers
├── repo/         # Repository layer (data access)
└── service/      # Business logic + DTOs

src/main/resources/org/example/posinventorysystem/
└── *.fxml, *.css  # Views and styling

database/
├── pos_inventory_schema.sql  # Table definitions
└── pos_inventory_seed.sql    # Sample/seed data
```

## 🚀 Getting Started

### Prerequisites
- JDK 21
- Maven
- MySQL 5.7+ / MariaDB 10.2+

### Setup
1. Create the database and run the schema + seed scripts:
   ```
   mysql -u root -p < database/pos_inventory_schema.sql
   mysql -u root -p < database/pos_inventory_seed.sql
   ```
2. Update the DB connection in `HikariDatabaseConfig.java` (currently hardcoded to `localhost:3306/posinventorysystem`, user `root`) to match your environment.
3. Run the app:
   ```
   mvn clean javafx:run
   ```

> ⚠️ **Note:** Database credentials are currently hardcoded in source. Before sharing this repo publicly, move them to an environment variable or config file and rotate the password.

## 📄 License

See [`LICENSE`](LICENSE).

---

<div align="center">

[⬆ Back to top](#-pos-inventory-system)

</div>