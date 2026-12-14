# Jaza Kikapu

A mobile commerce and community donation app — originally an Android/Java app backed by Firebase (Auth, Realtime Database, Storage). This directory now also contains a **web prototype** that preserves the shop, basket, checkout, orders, donations, and partner features using a JDK-only HTTP server plus browser `localStorage` instead of Firebase.

> The runnable demo is the Java-served web app described below. The original Android sources under `app/` (and `google-services.json`) are retained as reference and are **not** the active runtime.

## Web prototype features

- **Product catalog** — browse/search/filter demo products (name, category, partner, best-value badge, stock) seeded from `data/products.json`.
- **Basket** — add/remove/adjust quantities with stock checks; subtotal, delivery fee (KES 300 for delivery), and total in KES.
- **Checkout simulation** — name/phone validation, delivery and simulated payment method (M-PESA simulated, card simulated, cash on pickup). No real payment is processed.
- **Order tracking** — placed orders appear under "My orders" with status (Pending → can be cancelled, which restocks items).
- **Community donations** — pick a cause (school fees, clean water, community kitchen), enter a KES amount, and record a simulated donation. Donation history and running total are kept locally.
- **Partners** — view the local makers and community groups behind the catalog (`data/partners.json`).

## Run guide (web prototype)

- **JDK 17** required. No other dependencies.

```bat
start.bat
```

or:

```bat
java --add-modules jdk.httpserver src\main\java\KikapuServer.java
```

Open <http://localhost:8080>. Set `PORT` to change the port.

## Routes

| Route | Purpose |
| --- | --- |
| `GET /` , `/index.html` | Single-page app |
| `GET /styles.css`, `/app.js` | Static assets |
| `GET /api/health` | `{"status":"ok"}` |
| `GET /api/products` | Product catalog (`data/products.json`) |
| `GET /api/partners` | Partners & donation causes (`data/partners.json`) |

Non-GET requests return 405; unknown routes return 404.

## Data & persistence

Cart, orders, and donation records persist in `localStorage` (key `jaza-kikapu-web-v1`). The "Reset demo data" button clears them. Product stock shown in the UI is a demo copy — the seeded `data/products.json` is not mutated between sessions.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

