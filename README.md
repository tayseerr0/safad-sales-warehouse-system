# SAFAD: Sales and Warehouse Management System

[![Tests](https://github.com/tayseerr0/safad-sales-warehouse-system/actions/workflows/tests.yml/badge.svg)](https://github.com/tayseerr0/safad-sales-warehouse-system/actions/workflows/tests.yml)

A Java desktop application for a trading business: products, suppliers, purchasing, sales, payments, stock across warehouses, and reporting. Built with JavaFX and MySQL by a two-person team.

![Dashboard with sales, stock alerts and recent invoices](docs/images/dashboard.png)

## Highlights

- **16-table relational schema** with foreign keys and check constraints.
- **Transactional workflows:** purchases, sales, payments and warehouse transfers commit or roll back as a unit, so a failed line never leaves stock half-updated.
- **Stock rules:** sales cannot exceed available stock, and purchases respect warehouse capacity.
- **27 SQL report queries** on purchasing, stock, sales and profit, 23 of them available in the interface.
- **Login** with salted PBKDF2 password hashes, and parameterized SQL for user input.
- **Tested against MySQL:** automated tests cover rollback, stock limits, payments, transfers, login and every report query.

![Purchase invoice ledger and editor](docs/images/purchases.png)

## Run it

You need JDK 21, Maven and MySQL 8.

1. Load the database. **The schema script deletes any existing `safad_db` database first.** From a terminal, run each command and enter your MySQL administrator password:

   ```sh
   mysql -u root -p -e "source database/safad_schema.sql"
   mysql -u root -p -e "source database/safad_sample_data.sql"
   ```

2. In MySQL, create a user that can only work with this database's data. Choose your own password:

   ```sql
   CREATE USER 'safad_app'@'localhost' IDENTIFIED BY 'choose-a-password';
   GRANT SELECT, INSERT, UPDATE, DELETE ON safad_db.* TO 'safad_app'@'localhost';
   ```

3. Set that password and start the app from the project folder:

   ```powershell
   $env:SAFAD_DB_PASSWORD = "choose-a-password"
   mvn javafx:run
   ```

   On macOS or Linux, use `export SAFAD_DB_PASSWORD="choose-a-password"`.

4. Log in with the sample account `demo` and password `safad-demo`.

`SAFAD_DB_URL` and `SAFAD_DB_USER` are optional. They default to `jdbc:mysql://localhost:3306/safad_db` and `safad_app`.

In IntelliJ, open `pom.xml` as a project and add `SAFAD_DB_PASSWORD` to the run configuration.

## Tests

`mvn test` runs the password tests. The database tests write to the database, so they only run when you set `SAFAD_TEST_DB=true`. Use a disposable database loaded with the sample data.

## Code guide

| Path | Role |
|---|---|
| `src/ui/` | JavaFX pages, login and styling |
| `src/dao/` | SQL, transactions and reports |
| `src/model/` | Domain models |
| `database/` | Schema and sample data |
| `test/` | Password and database workflow tests |

`database/safad_add_supplier_country.sql` upgrades databases created before suppliers had a country.

## Team

Built by Tayseer Samara and a teammate, who designed the database together. Tayseer built the purchasing, inventory, transfer, payment and login code and most of the interface. The teammate built the client, warehouse and sales data access and most of the sales reports. Sales invoice handling was shared.

## Limitations

This is a university project for local use. All accounts have the same access, there are no user roles, and new accounts can only be added in the database.
