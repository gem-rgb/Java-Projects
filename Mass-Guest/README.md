# Mass-Guest

> **Category**: Firebase & Cloud Services
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application
> **Runnable app**: Java 17 single-file HTTP server + browser web prototype

## Overview

This project began as an Android visitor-registration and event-attendance
tracking app featuring Firebase Storage photo attachments, real-time guest
cataloging, and responsive list rendering.

The runnable version is now a **self-contained web prototype**: a JDK-only Java
HTTP server (`src/main/java/GuestRegistryServer.java`) serves a static frontend
(`index.html`, `styles.css`, `app.js`) plus a JSON demo catalog
(`data/guests.json`). All registry state lives in the browser's `localStorage` —
**Firebase is not used at runtime**. Guest photos are initials-avatar
placeholders; no image upload is possible without a real backend.

The original Android/Firebase sources under `app/` are kept unchanged as
reference material.

## Key Features (web prototype)

- Guest registration form (name, email, phone, event) with validation:
  required fields, email format, phone length, duplicate-email check
- Check-in / undo check-in workflow with status badges
- Registry table with gradient initials photo placeholders
- Search/filter across name, email, phone, and event
- Stats row (registered, checked in, events, shown)
- Edit and delete guest actions
- Live updates across browser tabs via the `storage` event
- Demo data seeded from `GET /api/guests`

## Getting Started

### Prerequisites
- **Java Development Kit**: JDK 17 or newer
- Any modern web browser

### Run
1. Double-click `start.bat`, or run:
   `java --add-modules jdk.httpserver src\main\java\GuestRegistryServer.java`
2. Open <http://localhost:8080>
3. Set `PORT` to change the port (default `8080`).

### Routes

| Route | Method | Description |
|---|---|---|
| `/`, `/index.html` | GET | Web UI |
| `/styles.css` | GET | Stylesheet |
| `/app.js` | GET | Frontend logic |
| `/api/health` | GET | Health check (`{"status":"ok"}`) |
| `/api/guests` | GET | Demo guest registry JSON |

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## License & Attribution

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
