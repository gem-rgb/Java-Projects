# Accelerator-Automated-Google-Maps — Live Location Tracker

> **Category**: Location & Maps  
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application

## Overview

An automated location-tracking demo originally built on Android Google Play Services (`FusedLocationProviderClient`), showing a live position marker, fix freshness/accuracy reporting, and a follow-camera mode. This repository now also ships a self-contained **web prototype** that recreates the same experience in the browser.

## Web prototype features

- **Stylized demo map**: a self-contained SVG map of East Africa (no external tiles or CDNs) with a grid, stylized river, and clickable landmarks.
- **Simulated live tracking**: a gentle random-walk position updates every 2 seconds with jittered accuracy and speed, plus a fading trail — clearly labeled **SIMULATED** in the UI.
- **Real location option**: "Use my real location" requests browser geolocation (with permission) and switches the status pill to **LIVE GPS**.
- **Position telemetry**: latitude, longitude, accuracy, fix age, speed, and update count — mirroring the Android app's freshness/accuracy reporting.
- **Follow mode**: the map view recentres and zooms on the marker; panning off or toggling follow returns to the full region. The setting persists in `localStorage`.
- **Nearby landmarks**: distances to bundled landmarks are computed with a haversine formula and sorted nearest-first.

## Run locally

Requirements: **JDK 17 or newer**.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port, e.g. `set PORT=9090` before running.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static UI plus `data/landmarks.json`. No build step, npm, or external services are required.

## Routes

| Route | Description |
| --- | --- |
| `/` | Web application (index.html) |
| `/styles.css`, `/app.js` | Static assets |
| `/api/health` | Health check, returns `{"status":"ok"}` |
| `/api/landmarks` | Bundled landmark catalog (`data/landmarks.json`) |

Only `GET` requests are supported. Responses include `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## Notes

- Simulated coordinates are demo data, not real GPS fixes; real tracking depends on browser geolocation support and user permission.
- The map is a stylized SVG, not Google Maps tiles.

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
