# Android-Firebase-Database-App-with-Java

> **Category**: Firebase & Cloud Services
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application
> **Runnable app**: Java 17 single-file HTTP server + browser web prototype

## Overview

This project began as an Android application implementing Firebase Realtime
Database for managing structured user accounts, with real-time data sync and a
dynamic list rendered through a custom RecyclerView adapter.

The runnable version is now a **self-contained web prototype**: a JDK-only Java
HTTP server (`src/main/java/UserDirectoryServer.java`) serves a static frontend
(`index.html`, `styles.css`, `app.js`) plus a JSON demo catalog
(`data/users.json`). All state lives in the browser's `localStorage` —
**Firebase is not used at runtime**. "Realtime" behavior is simulated with the
`storage` event so open tabs stay in sync.

The original Android/Firebase sources under `app/` are kept unchanged as
reference material.

## Key Features (web prototype)

- User CRUD (create, edit, delete) with validation: required fields, email
  format, phone length, duplicate-email check
- Search/filter across name, email, and phone
- Stats row (total users, shown, email domains)
- Avatar placeholders generated from names (gradient initials)
- Live updates across browser tabs via the `storage` event
- Demo data seeded from `GET /api/users`

## Getting Started

### Prerequisites
- **Java Development Kit**: JDK 17 or newer
- Any modern web browser

### Run
1. Double-click `start.bat`, or run:
   `java --add-modules jdk.httpserver src\main\java\UserDirectoryServer.java`
2. Open <http://localhost:8080>
3. Set `PORT` to change the port (default `8080`).

### Routes

| Route | Method | Description |
|---|---|---|
| `/`, `/index.html` | GET | Web UI |
| `/styles.css` | GET | Stylesheet |
| `/app.js` | GET | Frontend logic |
| `/api/health` | GET | Health check (`{"status":"ok"}`) |
| `/api/users` | GET | Demo users JSON |

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## License & Attribution

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
