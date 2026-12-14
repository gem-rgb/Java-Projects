# Firebase-Storage-App

> **Category**: Firebase & Cloud Services
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application
> **Runnable app**: Java 17 single-file HTTP server + browser web prototype

## Overview

This project began as an Android media gallery application supporting image
uploads to Firebase Cloud Storage, metadata synchronization via Firebase
Database, detailed item inspection (`DetailsActivity`), and context-menu
actions including deletion.

The runnable version is now a **self-contained web prototype**: a JDK-only Java
HTTP server (`src/main/java/StorageGalleryServer.java`) serves a static
frontend (`index.html`, `styles.css`, `app.js`) plus a JSON demo catalog
(`data/images.json`). All gallery state lives in the browser's `localStorage` —
**Firebase is not used at runtime**. Uploads are simulated with a progress bar
and produce a gradient placeholder "image".

The original Android/Firebase sources under `app/` are kept unchanged as
reference material.

## Key Features (web prototype)

- Image gallery with gradient placeholder "images" (no external assets)
- Simulated upload flow: title, description, file picker, progress bar
- Right-click / "Actions" context menu: view details, mark downloaded, delete
- Details modal with metadata (author, size, date, downloads, ID)
- Search/filter, stats row (images, total size, shown)
- Live updates across browser tabs via the `storage` event
- Demo data seeded from `GET /api/images`

## Getting Started

### Prerequisites
- **Java Development Kit**: JDK 17 or newer
- Any modern web browser

### Run
1. Double-click `start.bat`, or run:
   `java --add-modules jdk.httpserver src\main\java\StorageGalleryServer.java`
2. Open <http://localhost:8080>
3. Set `PORT` to change the port (default `8080`).

### Routes

| Route | Method | Description |
|---|---|---|
| `/`, `/index.html` | GET | Web UI |
| `/styles.css` | GET | Stylesheet |
| `/app.js` | GET | Frontend logic |
| `/api/health` | GET | Health check (`{"status":"ok"}`) |
| `/api/images` | GET | Demo image catalog JSON |

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## License & Attribution

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
