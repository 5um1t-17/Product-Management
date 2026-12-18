# Stockroom Product Management System

A Java-first product and order system. Spring Boot runs the application on embedded Apache Tomcat. Spring MVC serves the storefront with Thymeleaf templates, and JSON API requests flow through Spring's `DispatcherServlet`. The project also includes a direct Jakarta `HttpServlet` status endpoint. The frontend uses Bootstrap with local HTML templates, CSS, and browser JavaScript. There is no Node, React, or Vite runtime requirement.

## Technology

- Java 17+, Spring Boot, Spring Web MVC, embedded Tomcat
- Jakarta Servlet API, Thymeleaf, Bootstrap 5
- Spring Data JPA, Hibernate, Spring Security, JWT, BCrypt
- MySQL or PostgreSQL, including optional Supabase PostgreSQL

## Run the application

Requirements are Java 17+ and Maven. The application requires a persistent MySQL or PostgreSQL database; it does not start with an in-memory database. Create the database schema first, then configure the connection in the root `.env` file. Hibernate uses `ddl-auto=validate`, so it checks the schema but does not create or alter tables.

### Choose and initialize a database

Run **one** schema script against a new, empty database:

- **MySQL:** `src/database/mysql.sql` creates the `stockroom` database and all required tables. From the project root, run:

  ```powershell
  mysql -u root -p < src\database\mysql.sql
  ```

- **Local PostgreSQL:** create the database, then apply `src/database/postgresql.sql`:

  ```powershell
  createdb -U postgres stockroom
  psql -h localhost -U postgres -d stockroom -v ON_ERROR_STOP=1 -f src\database\postgresql.sql
  ```

- **Supabase PostgreSQL:** open the Supabase project's SQL Editor and run `src/database/postgresql.sql` there. Get the database connection details from the project's **Connect** dialog; the app uses JDBC, not the Supabase API keys.

The scripts create the schema and seed the three roles. On first startup, the app adds sample categories and products if the products table is empty.

### Configure the database connection

Copy `.env.example` to `.env` in the project root and fill in the values for **one** database. For MySQL or local PostgreSQL, set:

```properties
DB_URL=jdbc:mysql://localhost:3306/stockroom
DB_USER=root
DB_PASSWORD=your_password
```

For local PostgreSQL, use `DB_URL=jdbc:postgresql://localhost:5432/stockroom` and your PostgreSQL username and password.

For Supabase, set these instead; they take precedence over the `DB_*` values:

```properties
SUPABASE_DB_URL=jdbc:postgresql://db.<project-ref>.supabase.co:5432/postgres?sslmode=require
SUPABASE_DB_USER=postgres
SUPABASE_DB_PASSWORD=your_database_password
```

Keep `.env` and real credentials private; `.env` is ignored by Git. Set `JWT_SECRET` to a random secret of at least 32 characters.

### Bootstrap administrator accounts

To create administrator accounts automatically, set all three `ADMIN_NAME`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD` values in `.env`. To also create a super administrator, set all three `SUPER_ADMIN_NAME`, `SUPER_ADMIN_EMAIL`, and `SUPER_ADMIN_PASSWORD` values. Use unique, strong passwords; each must be 8–72 characters. Leave a role's three values unset to skip creating that account.

On startup, the app creates a configured account only if its email is not already registered. Existing accounts are not promoted, renamed, or given a new password by these settings. Manage existing roles through the SUPER_ADMIN console or the database. Registration through the storefront continues to create USER accounts.

The values are read from `.env`; no default administrator credentials are embedded in the SQL scripts. For database-backed login, the created account's name, email, role, and BCrypt password hash are stored in the database. The plaintext password is not stored there.

Product prices are displayed in Indian rupees (INR). Admins can add a product image by uploading a JPEG or PNG up to 5 MB, pasting an image/link, or providing an image URL. Uploaded images are stored as binary data in the `product_images` database table, so uploaded photos persist with the database and do not require a storage bucket. Product ratings are averaged from saved 1–5 star reviews. Only users with a delivered order can rate, and each user can update one rating per product. Existing databases must run the matching product-ratings migration in `src/database/` before the application starts.

### Start the server

From the project root, run:

```powershell
mvn spring-boot:run
```

Open http://localhost:8080.

## Deploy to Vercel with Supabase

This project uses Vercel's Container runtime, which starts the Spring Boot server from [`Dockerfile.vercel`](Dockerfile.vercel). The Vercel project configuration is in [`vercel.json`](vercel.json).

1. Create a Supabase project. In its SQL Editor, run `src/database/postgresql.sql`.
2. If this is an existing Supabase database, run this once in the Supabase SQL Editor to create the image table. A fresh database gets it from `src/database/postgresql.sql`.

   ```sql
   CREATE TABLE IF NOT EXISTS product_images (
       id VARCHAR(36) PRIMARY KEY,
       content_type VARCHAR(32) NOT NULL CHECK (content_type IN ('image/jpeg', 'image/png')),
       image_data BYTEA NOT NULL,
       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
   );
   ```

3. In Supabase **Connect**, select the shared **Transaction pooler** connection. Vercel can start multiple short-lived app instances, so use transaction mode to avoid consuming a separate database connection for every instance. Use the pooler host and username exactly as shown by Supabase. The transaction pooler uses port `6543`.
4. In Vercel, import this GitHub repository as a new project. Leave the root directory at the repository root and allow the Container framework to use `Dockerfile.vercel`.
5. Add these environment variables in the Vercel project settings for Production and Preview as needed:

   ```text
   SUPABASE_DB_URL=jdbc:postgresql://<transaction-pooler-host>:6543/postgres?sslmode=require&prepareThreshold=0
   SUPABASE_DB_USER=<username-from-supabase-connect>
   SUPABASE_DB_PASSWORD=<database-password>
   JWT_SECRET=<a-random-secret-of-at-least-32-characters>
   ADMIN_NAME=<initial-admin-name>
   ADMIN_EMAIL=<initial-admin-email>
   ADMIN_PASSWORD=<strong-password>
   SUPER_ADMIN_NAME=<initial-super-admin-name>
   SUPER_ADMIN_EMAIL=<initial-super-admin-email>
   SUPER_ADMIN_PASSWORD=<different-strong-password>
   ```

   Keep database credentials and account passwords in Vercel's environment-variable settings. Do not commit secrets to `.env`, `vercel.json`, or source control. The app reads the database URL, username, and password separately, so use the JDBC URL without credentials in its authority section. `prepareThreshold=0` disables PostgreSQL JDBC prepared statements, which are unsupported by Supabase's shared transaction pooler. Keep the pooler host and username exactly as Supabase displays them. The storefront and API share one origin, so no CORS environment variable is needed.

6. Deploy from Vercel. The app listens on Vercel's assigned `PORT` and stores new uploaded product images in the Supabase PostgreSQL database.

**Existing Supabase database:** Before deploying, run this in the Supabase SQL Editor. It adds the saved shop-card controls and independent home-radar scale and X/Y controls. Hibernate validates these columns when the app starts.

```sql
ALTER TABLE products ADD COLUMN IF NOT EXISTS image_scale INTEGER NOT NULL DEFAULT 100;
ALTER TABLE products ADD COLUMN IF NOT EXISTS image_position_x INTEGER NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN IF NOT EXISTS image_position_y INTEGER NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN IF NOT EXISTS radar_image_scale INTEGER NOT NULL DEFAULT 100;
ALTER TABLE products ADD COLUMN IF NOT EXISTS radar_image_position_x INTEGER NOT NULL DEFAULT 0;
ALTER TABLE products ADD COLUMN IF NOT EXISTS radar_image_position_y INTEGER NOT NULL DEFAULT 0;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_product_image_scale') THEN
        ALTER TABLE products ADD CONSTRAINT chk_product_image_scale CHECK (image_scale BETWEEN 50 AND 200);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_product_image_position') THEN
        ALTER TABLE products ADD CONSTRAINT chk_product_image_position
            CHECK (image_position_x BETWEEN -50 AND 50 AND image_position_y BETWEEN -50 AND 50);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_product_radar_image_scale') THEN
        ALTER TABLE products ADD CONSTRAINT chk_product_radar_image_scale
            CHECK (radar_image_scale BETWEEN 50 AND 200);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'chk_product_radar_image_position') THEN
        ALTER TABLE products ADD CONSTRAINT chk_product_radar_image_position
            CHECK (radar_image_position_x BETWEEN -50 AND 50 AND radar_image_position_y BETWEEN -50 AND 50);
    END IF;
END $$;
```

**Existing uploads:** Older products may still contain `/uploads/...` paths from Vercel's temporary filesystem. Those files are not migrated automatically and may already be gone. Re-upload any missing product photos after deploying the database-backed image change. Images in the ignored local `uploads/` folder are not included in deployments.

## Database tables and roles

The normalized SQL schemas are in [`src/database/mysql.sql`](src/database/mysql.sql) and [`src/database/postgresql.sql`](src/database/postgresql.sql). See [`src/database/README.md`](src/database/README.md) for import commands, relationships, and checkout rules. They include the ten core assignment tables, the ratings table, and separate `roles` and `inventory` tables.

JPA entities map `roles`, `users`, `categories`, `products`, `inventory`, `cart`, `cart_items`, `addresses`, `orders`, `order_items`, and `product_ratings`. User roles are `USER`, `ADMIN`, and `SUPER_ADMIN`. Checkout validates stock and writes the order while decrementing inventory inside one transaction. Insufficient stock aborts the checkout.

- `USER` browses products, manages their cart and addresses, checks out, and views their orders.
- `ADMIN` creates and updates products and inventory.
- `SUPER_ADMIN` can also create categories, update user roles, and view every order.

Registration creates `USER` accounts. After an `ADMIN` or `SUPER_ADMIN` signs in, **Manage store** opens the role-appropriate product, inventory, category, and account controls. The API independently enforces the same role permissions. You can bootstrap the first super admin using the optional `.env` settings above; for an already-registered account, update its `role_id` to the `SUPER_ADMIN` role in the database or use an existing SUPER_ADMIN console.

## Web routes

- `/` renders the home hero and a scrollable product catalog with add-to-bag controls.
- `/shop` opens the full product catalog and filters as a separate route.
- `/about` displays the store story.
- `/servlet/status` is the directly implemented Jakarta `HttpServlet` status response.
## REST API

API base path is `/api`. Protected routes require `Authorization: Bearer <token>`.

| Method | Path | Access | Purpose |
| --- | --- | --- | --- |
| GET | `/api/health` | Public | Service status |
| POST | `/api/auth/register` | Public | Create account `{name,email,password}` |
| POST | `/api/auth/login` | Public | Sign in `{email,password}` |
| GET | `/api/auth/me` | Signed in | Current account |
| GET | `/api/categories` | Public | List categories |
| POST | `/api/categories` | SUPER_ADMIN | Create category |
| GET | `/api/products` | Public | List active products |
| GET | `/api/products/{id}/ratings` | Public | Get the real rating average and count |
| POST | `/api/products/{id}/ratings` | Signed in, delivered buyer | Add or update a 1–5 star rating |
| POST | `/api/products` | ADMIN+ | Add product |
| PATCH | `/api/products/{id}` | ADMIN+ | Update a product |
| POST | `/api/admin/images` | ADMIN+ | Upload a JPEG/PNG product image (`multipart/form-data`, field `file`) |
| GET | `/api/cart` | Signed in | Current user's cart |
| POST | `/api/cart` | Signed in | Add `{productId,quantity}` |
| PATCH | `/api/cart/{id}` | Signed in | Set quantity, zero removes item |
| GET | `/api/addresses` | Signed in | List own addresses |
| POST | `/api/addresses` | Signed in | Add delivery address |
| POST | `/api/checkout` | Signed in | Validate stock and place order `{addressId}` |
| GET | `/api/orders` | Signed in | Own orders, or all for SUPER_ADMIN |
| GET | `/api/admin/users` | SUPER_ADMIN | List users |
| GET | `/api/admin/users/{id}` | SUPER_ADMIN | Get a user |
| POST | `/api/admin/users` | SUPER_ADMIN | Create a user `{name,email,password,role}` |
| PUT | `/api/admin/users/{id}` | SUPER_ADMIN | Update a user's name and email `{name,email}` |
| PATCH | `/api/admin/users/{id}/role` | SUPER_ADMIN | Set role `{ "role":"ADMIN" }` |

Example registration request:

```sh
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"name":"Ari","email":"ari@example.com","password":"good-password-123"}'
```

## Project structure

```text
src/main/java/com/stockroom/          Java application, servlet, MVC controller, REST API, JPA and security
src/main/resources/templates/         Thymeleaf storefront template
src/main/resources/static/            Bootstrap-integrated CSS and browser interactions
src/main/resources/application*.properties
.env.example                          MySQL default and optional Supabase settings
```

## Background-removal model and runtime notices

The admin image editor downloads `u2netp.onnx` on first use from the [edgetools/u2netp model repository](https://huggingface.co/edgetools/u2netp). This 4.36 MiB file is a byte-for-byte mirror of the U²-Net small model and is licensed under Apache-2.0. Its pinned SHA-256 is `309c8469258dda742793dce0ebea8e6dd393174f89934733ecc8b14c76f4ddd8`.

The U²-Net authors hold the model copyright. See the [upstream project](https://github.com/xuebinqin/U-2-Net) and [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

The browser runs the model with [ONNX Runtime Web](https://github.com/microsoft/onnxruntime), licensed under the MIT License. Copyright (c) Microsoft Corporation. See the [MIT license](https://github.com/microsoft/onnxruntime/blob/main/LICENSE).
