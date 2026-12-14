# Jaza Kikapu Admin

The administrative companion to Jaza Kikapu — originally an Android/Java app using Firebase Auth, Realtime Database, and Storage for product uploads. This directory now also contains a **web prototype** that preserves the admin workflow: catalog management, an "inventory photo" placeholder, and order/item tracking, using a JDK-only HTTP server plus browser `localStorage` instead of Firebase.

> The runnable demo is the Java-served web app described below. The original Android sources under `app/` (and `google-services.json`) are retained as reference and are **not** the active runtime.

## Web prototype features

- **Product management** — browse/search/filter the catalog; add, edit, and delete products. Validation mirrors the Android `AddProductActivity`: name, price/amount, stock, and description are required.
- **Inventory photo placeholder** — pick an image file; it is downscaled and stored as a JPEG data URL in `localStorage` (a stand-in for the Firebase Storage upload + Glide preview in the Android app).
- **Orders & items tracking** — seeded demo orders (`data/orders.json`) plus any orders created by the customer-facing Jaza Kikapu web prototype on the same browser. Filter by status or search customer/items; move Pending orders to Shipped or Delivered.
- **Stock visibility** — in-stock / low-stock / out-of-stock badges per product.

## Run guide (web prototype)

- **JDK 17** required. No other dependencies.

```bat
start.bat
```

or:

```bat
java --add-modules jdk.httpserver src\main\java\KikapuAdminServer.java
```

Open <http://localhost:8080>. Set `PORT` to change the port.

## Routes

| Route | Purpose |
| --- | --- |
| `GET /` , `/index.html` | Single-page app |
| `GET /styles.css`, `/app.js` | Static assets |
| `GET /api/health` | `{"status":"ok"}` |
| `GET /api/products` | Seed product catalog (`data/products.json`) |
| `GET /api/orders` | Demo orders (`data/orders.json`) |

Non-GET requests return 405; unknown routes return 404.

## Data & persistence

Catalog edits, added products, photos, and order-status changes persist in `localStorage` (key `jaza-kikapu-admin-web-v1`). "Reset demo data" restores the seeded catalog. Prices are in KES.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

