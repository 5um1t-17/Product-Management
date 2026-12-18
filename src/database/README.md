# Database schemas

`mysql.sql` targets MySQL Server 8.0.16 or newer. MySQL Workbench is the client used to execute the script; it does not replace the MySQL Server installation. `postgresql.sql` targets PostgreSQL 14 or newer and can be run in Supabase's SQL editor. Choose one database. Supabase is optional.

Both scripts create the ten core assignment tables, the `product_ratings` table, and seed the three roles. Use `SUPER_ADMIN` as the stored value for the display label “SUPER ADMIN”. Passwords must contain BCrypt hashes.

| Table | Relationship or purpose |
| --- | --- |
| roles | USER, ADMIN, SUPER_ADMIN |
| users | Each user references one role |
| categories | Unique category names |
| products | Category, price, enabled status, and image card scale |
| inventory | One row per product with quantity and version |
| cart | One cart per user |
| cart_items | One line per product per cart |
| addresses | Addresses owned by users |
| orders | User, owned delivery address, total, status, timestamp |
| order_items | Purchased product name, unit price, and quantity snapshots |
| product_ratings | One 1–5 star rating per user and product |

## Import

Run scripts once against an empty database. They contain no DROP statements and intentionally fail if tables already exist. MySQL DDL may commit each statement independently. PostgreSQL creation is wrapped in a transaction.

### Existing databases

These are initial-schema scripts, not upgrade scripts. Do not run them against a database that already contains the core tables. Both scripts already define `product_ratings`; if an existing database is missing that table, back it up and apply the `CREATE TABLE product_ratings` definition from the matching schema file. Existing databases may need `featured BOOLEAN NOT NULL DEFAULT FALSE` on `products`. Shop-card controls use `image_scale`, `image_position_x`, and `image_position_y`. Home-radar controls use independent `radar_image_scale`, `radar_image_position_x`, and `radar_image_position_y` columns, all with matching range constraints. Add these to existing MySQL or PostgreSQL databases before deploying the updated app. For the current Supabase database, the README deployment section gives the SQL Editor commands. These are direct schema updates. No migration file is used.

### MySQL Workbench

1. Connect to a MySQL Server 8.0.16+ instance with permission to create databases and tables.
2. Open `src/database/mysql.sql` in Workbench.
3. Execute the entire script with the lightning-bolt button. It creates and selects the `stockroom` database, then creates the tables and seeds only the role names.

Run this against a new, empty `stockroom` database. Do not rerun it against an existing schema. The script does not add administrator credentials.

### PostgreSQL with pgAdmin or Supabase

MySQL Workbench is for MySQL servers; use pgAdmin's Query Tool or the Supabase SQL Editor for PostgreSQL. First create and connect to an empty `stockroom` database (for Supabase, select the project's database), then open `src/database/postgresql.sql` and execute the full script. It creates tables in the `public` schema and seeds role names only. Do not rerun it over existing tables.

```sh
mysql -u root -p < src/database/mysql.sql
psql -h localhost -U postgres -d stockroom -v ON_ERROR_STOP=1 -f src/database/postgresql.sql
```

For Supabase, run `postgresql.sql` in the project's SQL editor or use its database connection with `psql`. The Java server connects through JDBC. No Supabase API keys are required by these scripts.

## Application compatibility

The Java entities map to these normalized tables, including `users.role_id` and the separate `inventory` table. Run the matching script against an empty database before starting the application. Hibernate uses `ddl-auto=validate`: it checks the existing schema and fails at startup if required tables or columns are missing; it does not create tables or migrate existing data. Back up and migrate any existing database before switching it to this schema.

## Checkout rules

Constraints reject negative stock, nonpositive item quantities, duplicate cart lines, and an order address belonging to another user. The application must still validate enabled products and inventory before payment or order creation.

Within one transaction, lock the user's cart and inventory rows using `SELECT ... FOR UPDATE` in consistent product-id order. Validate every cart item, create the order and item snapshots, decrement stock, and clear the cart. Commit only after all operations succeed. Roll back the entire transaction if any item is unavailable or has insufficient stock. An alternative is optimistic locking using the inventory `version` column with conflict handling. The column alone does not implement locking.

Role permissions, checkout sequencing, and calculated totals must be enforced in the Java service layer. These DDL scripts do not implement payment processing or those service rules.
