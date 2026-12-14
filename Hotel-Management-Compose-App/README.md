# Imena Hotel Manager

An offline-first hotel operations app — originally built for Android with Kotlin and Jetpack Compose, persisted locally with Room/SQLite. This directory now also contains a **web prototype** that mirrors the same features: a JDK-only HTTP server serves a static single-page app, and all operational records live in the browser's `localStorage`.

> The runnable demo is the Java-served web app described below. The original Android/Kotlin sources under `app/` are retained as reference and are **not** the active runtime.

## Web prototype features

All ten capabilities from the Android app are ported:

1. **Room search and booking** — filter by dates, guest capacity, category, room number, and amenities; availability respects overlapping non-cancelled reservations and room condition.
2. **Reservation management** — search/filter reservations, review dates and guest details, cancel confirmed bookings, and share invoice summaries.
3. **Check-in and check-out** — transition reservation status and record timestamps; checkout automatically queues a housekeeping task and marks the room "Needs cleaning".
4. **Invoices and payment records** — a KES invoice is generated per reservation; record Manual/cash, Bank transfer, Safaricom M-PESA, or Airtel Money payments, partial payments, references, and balances. Mobile-money entries require a provider transaction reference, matching the Android validation.
5. **Housekeeping and maintenance** — create work items, track Open / In progress / Done; a room returns to "Ready" only when all its tasks are done, and open maintenance keeps it unavailable.
6. **Room recommendations** — after date/guest filters, rooms are ranked by smart-pricing estimate then base rate.
7. **Smart pricing estimate** — weekend (Fri/Sat), lead-time, and occupancy adjustments on the base rate, clamped to ±20%/+50% and rounded to KES 100 — same heuristic as `HotelRules.kt`.
8. **Booking outlook** — 30-day occupancy estimate plus a per-day booked-room bar chart derived from local bookings.
9. **Hotel helper** — FAQ matcher over a local keyword corpus (`data/helpers.json`, English/Swahili keywords), not a cloud LLM.
10. **Review sentiment estimate** — rating plus local English/Swahili keyword scoring into Positive / Mixed / Needs attention; review text never leaves the browser.

## Run guide (web prototype)

- **JDK 17** required. No other dependencies — the server uses only `com.sun.net.httpserver` from the JDK.

```bat
start.bat
```

or manually:

```bat
java --add-modules jdk.httpserver src\main\java\HotelManagerServer.java
```

Then open <http://localhost:8080>. Set the `PORT` environment variable to use a different port.

## Routes

| Route | Purpose |
| --- | --- |
| `GET /` , `/index.html` | Single-page app |
| `GET /styles.css`, `/app.js` | Static assets |
| `GET /api/health` | `{"status":"ok"}` health check |
| `GET /api/rooms` | Demo room catalog (`data/rooms.json`) |
| `GET /api/helpers` | Hotel-helper FAQ corpus (`data/helpers.json`) |

All other routes return 404; non-GET requests return 405.

## Data & persistence

- Room catalog is seeded once from `/api/rooms` into `localStorage` (key `imena-hotel-web-v1`).
- Reservations, invoices, payments, tasks, and reviews persist in `localStorage`; "Reset demo data" in the header clears them.
- Currency is KES. Payment entries are staff-recorded records, **not** real M-PESA/Airtel Money charges — live collection still requires a trusted HTTPS merchant backend, exactly as noted for the Android app.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

