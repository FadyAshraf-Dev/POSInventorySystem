<div align="center">

# STOCKLINE

### A Desktop Point of Sale & Inventory Management System

**One workspace for sales, stock, purchasing, and store operations.**

<br>

[![Java](https://img.shields.io/badge/Java-21-0D2F66?style=for-the-badge&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![JavaFX](https://img.shields.io/badge/JavaFX-21.0.6-2B579A?style=for-the-badge&logo=java&logoColor=white)](https://openjfx.io/)
[![Maven](https://img.shields.io/badge/Maven-Build-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![MySQL](https://img.shields.io/badge/MySQL-Database-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![HikariCP](https://img.shields.io/badge/HikariCP-7.1.0-4479A1?style=for-the-badge)](https://github.com/brettwooldridge/HikariCP)
[![License](https://img.shields.io/badge/License-MIT-2E8B57?style=for-the-badge)](LICENSE)


[Explore the Repository](https://github.com)
&nbsp; • &nbsp;
[Report an Issue](https://github.com)
&nbsp; • &nbsp;
[View Pull Requests](https://github.com)

<br>

<img src="docs/screenshots/demo.gif" alt="Stockline Application Demo" width="850"/>

</div>

---

## Table of Contents

- [Overview](#-overview)
- [Screenshots](#-screenshots)
- [What Stockline Offers](#-what-stockline-offers)
- [Application Architecture](#-application-architecture)
- [Technology Stack](#-technology-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [Database Setup](#-database-setup)
- [Running the Application](#-running-the-application)
- [The Team](#the-team)
- [Development Workflow](#-development-workflow)
- [Known Notes](#-known-notes)
- [License](#-license)

---

## 📦 Overview

**Stockline** is a Java desktop application built to support the day-to-day workflow of a retail store. It brings point-of-sale operations and inventory management together in one JavaFX interface, backed by a MySQL database.

The application is organized into clear layers rather than placing database queries and business rules directly inside the UI. JavaFX controllers handle presentation, service classes enforce business rules, repositories manage persistence, and HikariCP manages database connections.

The project was developed collaboratively, with responsibilities spanning database design, data access, business logic, JavaFX screens, and application integration.

---

## 📸 Screenshots

<div align="center">
<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/login.png" alt="Login Screen" width="100%"/>
      <br>
      <sub><b>Login & Role-Based Authentication</b></sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/dashboard.png" alt="Dashboard Screen" width="100%"/>
      <br>
      <sub><b>Store Overview & Dashboard</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/pos-sale.png" alt="POS Checkout Screen" width="100%"/>
      <br>
      <sub><b>Point of Sale Checkout</b></sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/pos-payment.png" alt="POS Payment Processing" width="100%"/>
      <br>
      <sub><b>Payment & Receipt Generation</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/inventory.png" alt="Inventory Management Screen" width="100%"/>
      <br>
      <sub><b>Inventory & Stock Tracking</b></sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/reports.png" alt="Sales and Profit Reports" width="100%"/>
      <br>
      <sub><b>Sales & Profit Reports</b></sub>
    </td>
  </tr>
</table>
</div>

---

## ✨ What Stockline Offers

### 🛒 Point of Sale
- Build a sale from products and quantities.
- Look up products using their barcode or product information.
- Calculate line discounts, invoice discounts, tax, and totals.
- Support cash, card, mobile, and other payment methods.
- Generate invoice numbers and receipts.
- Validate stock availability before completing a sale.

### 📦 Inventory Management
- Maintain products, categories, and units.
- Track current stock quantities and reorder levels.
- Record stock movements instead of treating inventory as a single editable number.
- Distinguish discontinued products from soft-deleted records.
- Keep historical product cost snapshots for more meaningful profit reporting.

### 🔁 Returns & Refunds
- Return selected items and quantities from a completed sale.
- Return the remaining items of an invoice through a full refund.
- Restore returned quantities to inventory through stock movements.
- Prevent returning more units than were originally sold and remain eligible for return.

### 🚚 Purchasing
- Record purchases from suppliers.
- Track purchase items, quantities, costs, and totals.
- Update inventory through purchase-related stock movements.

### 📊 Reports & Dashboard
- View sales and inventory summaries.
- Review sales history and invoice details.
- Track top-selling products and low-stock items.
- Filter reports by date range.
- Use stored sale-time unit costs for historical profit calculations.

### 👥 Store & User Management
- Manage customers and suppliers.
- Manage users and their roles.
- Separate **Admin** and **Cashier** access.
- Configure store details, currency, and tax settings.

---

## 🧱 Application Architecture

Stockline follows a layered architecture designed to keep responsibilities separated and the codebase maintainable.

```mermaid
flowchart TD
    A["JavaFX Views<br/>FXML + CSS"] --> B["Controllers"]
    B --> C["Service Layer<br/>Business Rules + Validation"]
    C --> D["Repository Layer<br/>SQL Operations"]
    D --> E["JDBC Executor"]
    E --> F["HikariCP Connection Pool"]
    F --> G[("MySQL Database")]

    H["CurrentUser / Access Control"] -.-> C
    I["Transaction Manager"] -.-> D
    J["DTOs"] -.-> C
```

### Layer Responsibilities

| Layer | Responsibility |
|---|---|
| **Presentation** | JavaFX FXML views and CSS define the desktop interface. |
| **Controllers** | Handle user interactions, screen state, and communication with services. |
| **Services** | Enforce business rules for sales, purchases, returns, inventory, authentication, and reporting. |
| **Repositories** | Encapsulate database queries and map SQL results to Java models. |
| **Data Infrastructure** | Provides JDBC execution helpers and a pooled HikariCP connection source. |
| **Database** | Stores users, products, transactions, payments, suppliers, customers, and stock movements. |

### Important Design Decisions

- **Transaction boundaries:** operations such as checkout and purchasing are executed transactionally so related database changes succeed or roll back together.
- **Repository contracts:** shared repository interfaces reduce duplicated persistence code while allowing specialized operations where needed.
- **Connection pooling:** HikariCP reuses database connections instead of repeatedly opening new ones.
- **Soft deletion:** deletable records retain their history through `deleted_at` rather than being immediately removed.
- **Stock ledger:** inventory changes are represented by movement records, making stock activity traceable.
- **Role-aware services:** authorization rules are enforced in the business layer, not only by hiding UI controls.
- **Sale-time cost snapshots:** each sale item stores its unit cost at the time of sale, helping reports avoid relying on a product's current cost.

---

## 🧰 Technology Stack

| Technology | Purpose |
|---|---|
| **Java 21** | Core application language |
| **JavaFX 21.0.6** | Desktop UI framework |
| **FXML** | Declarative UI layouts |
| **CSS** | UI styling |
| **JDBC** | Relational database access |
| **MySQL** | Persistent data storage |
| **HikariCP 7.1.0** | JDBC connection pooling |
| **Maven** | Dependency and build management |
| **JUnit 5** | Test framework dependencies |

---

## 🗂 Project Structure

```text
Stockline/
├── database/
│   ├── pos_inventory_schema.sql
│   └── pos_inventory_seed.sql
│
├── docs/
│   ├── branding/                  # Logo and brand mark SVGs
│   └── screenshots/               # Application screenshots and demo GIF
│
├── src/
│   └── main/
│       ├── java/
│       │   ├── org/example/posinventorysystem/
│       │   │   ├── app/           # Application startup and shared context
│       │   │   ├── controller/    # JavaFX controllers
│       │   │   ├── data/          # JDBC helpers and HikariCP configuration
│       │   │   ├── model/         # Domain models
│       │   │   ├── navigation/    # View navigation and UI utilities
│       │   │   ├── repo/          # Repositories and transaction support
│       │   │   └── service/       # Business logic, validation, and DTOs
│       │   └── module-info.java
│       │
│       └── resources/
│           └── org/example/posinventorysystem/
│               ├── *.fxml         # Application screens
│               └── *.css          # Application styles
│
├── .mvn/
├── mvnw
├── mvnw.cmd
├── pom.xml
└── LICENSE
```

---

## 🚀 Getting Started

### Prerequisites

Make sure the following are installed:

- **JDK 21**
- **MySQL 5.7+** or **MariaDB 10.2+**
- Git
- A terminal or IDE capable of running Maven projects

The project includes the Maven Wrapper, so a separate Maven installation is not required.

### Clone the Repository

```bash
git clone https://github.com
/FadyAshraf-Dev/Stockline.git
cd Stockline
```

---

## 🗄 Database Setup

1. Start your MySQL or MariaDB server.
2. Create the application database:

```sql
CREATE DATABASE posinventorysystem
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
```

3. Run the schema script:

```bash
mysql -u YOUR_USERNAME -p posinventorysystem < database/pos_inventory_schema.sql
```

4. Load the sample data:

```bash
mysql -u YOUR_USERNAME -p posinventorysystem < database/pos_inventory_seed.sql
```

### Configure the Database Connection

Before launching the application, open:

```text
src/main/java/org/example/posinventorysystem/data/HikariDatabaseConfig.java
```

Update the JDBC URL, database username, and password to match your local MySQL configuration.

> **Important:** Database credentials are currently configured directly in the source file for this project setup. Replace the local values with your own credentials, and never commit real passwords or production credentials to the repository.

---

## ▶️ Running the Application

### Windows

```powershell
.\mvnw.cmd clean javafx:run
```

### macOS / Linux

```bash
chmod +x mvnw
./mvnw clean javafx:run
```

Maven will resolve the project dependencies and launch the JavaFX application.

---

## The Team

<br>

<div align="center">
<table>
<tr>

<td align="center" width="250px">
<img src="https://github.com/FadyAshraf-Dev.png" width="100px" alt="Fady Ashraf"/>
<br>
<a href="https://github.com/FadyAshraf-Dev">Fady Ashraf</a>
<br>
<sub>Project Lead • Database Design • Backend Integration</sub>
</td>

<td align="center" width="250px">
<img src="https://github.com/AbdoWalid1451.png" width="100px" alt="Abdulrahman Walid"/>
<br>
<a href="https://github.com/AbdoWalid1451">Abdulrahman Walid</a>
<br>
<sub>Business Logic • Service Layer • Transactions</sub>
</td>

<td align="center" width="250px">
<img src="https://github.com/ziadahmed-max.png" width="100px" alt="Ziad Ahmed"/>
<br>
<a href="https://github.com/ziadahmed-max">Ziad Ahmed</a>
<br>
<sub>JavaFX UI • FXML Screens • Dashboard</sub>
</td>

<td align="center" width="250px">
<img src="https://github.com/polasamir21.png" width="100px" alt="Polasamir"/>
<br>
<a href="https://github.com/polasamir21">Polasamir</a>
<br>
<sub>JavaFX UI • Cashier Workflow • Login Interface</sub>
</td>

<td align="center" width="250px">
    <img src="https://github.com/zeyvd1.png" width="100px" alt="zeyvd1"/>
    <br>
    <a href="https://github.com/zeyvd1">zeyvd1</a>
    <br>
    <sub>Controller Logic • Application Navigation • App Context & Database Configuration</sub>
</td>

</tr>
</table>
</div>

<br>

---

## 🔄 Development Workflow

The project uses a branch-and-pull-request workflow to keep changes reviewable and the `main` branch organized.

1. Work on a focused feature or fix in its own branch.
2. Open a pull request describing the change and its impact.
3. Review the affected layers and resolve requested changes.
4. Merge the completed work into `main`.
5. Integrate and verify the application as a whole.

Useful project links:

- [Pull Requests](https://github.com/FadyAshraf-Dev/Stockline/pulls)
- [Commit History](https://github.com/FadyAshraf-Dev/Stockline/commits/main)
- [Contributors Graph](https://github.com/FadyAshraf-Dev/Stockline/graphs/contributors)
- [Issues](https://github.com/FadyAshraf-Dev/Stockline/issues)

---

## 📝 Known Notes

- The application expects a locally available MySQL-compatible database using the configured JDBC connection.
- Update the database credentials in `HikariDatabaseConfig` before running the application.
- The seed script contains demonstration records. Review and replace sample account credentials before using the application beyond local development.
- The project is an actively developed academic/team project; validate the build and runtime behavior in your own environment before relying on it in production.

---

## 📜 License

This project is licensed under the **MIT License**. You are free to use, modify, and distribute the software under the terms of the license.

See the [LICENSE](LICENSE) file for the full license text.

<div align="center">

---

**Built with Java, JavaFX, MySQL, and teamwork.**

<sub>Stockline — keeping store operations connected.</sub>

</div>
