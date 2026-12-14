# Accelerator-Hardcoded-Location-Maps — East Africa Place Guide

> **Category**: Location & Maps  
> **Package**: `com.king.myacceleretorlocation`  
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application

## Overview

An East Africa travel guide originally built around Google Maps on Android: browse a curated catalog of cities and local places, search and filter the map, save favorites, revisit recent places, and hand off directions to a maps app.

This repository now also ships a self-contained **web prototype** that recreates the guide in the browser with a stylized SVG map — no API keys, map tiles, or external services required.

## Web prototype features

- **Curated place catalog**: the same fourteen bundled entries across Dodoma, Nairobi, Kigali, Kampala, and Dar es Salaam (cities, the Kigali Genocide Memorial, Kimironko and Kariakoo markets, Uhuru Park, museums, Kasubi Tombs, Nyerere Square, and more), served from `data/places.json`.
- **Search and filters**: search by place or city; filter by city, nature, culture, markets, saved places, recents, or places within 50 km of your location.
- **Stylized map**: an SVG map of the region with category-colored pins; dimmed pins for filtered-out places, tap/click to select.
- **Place details**: name, city/region, category, description, and distance when location is enabled.
- **Favorites and recents**: saved places and recent selections persist in browser `localStorage` (like the Android app's `SharedPreferences`).
- **Directions handoff**: opens Google Maps directions in a new tab via a standard `maps/dir` link — the web equivalent of the Android navigation intent.
- **My location**: optional browser geolocation powers distances and the "Nearby" filter (50 km radius over the bundled catalog, same as the Android version).

## Run locally

Requirements: **JDK 17 or newer**.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static UI plus the place catalog. No build step or external services are required.

## Routes

| Route | Description |
| --- | --- |
| `/` | Web application (index.html) |
| `/styles.css`, `/app.js` | Static assets |
| `/api/health` | Health check, returns `{"status":"ok"}` |
| `/api/places` | Place catalog (`data/places.json`) |

Only `GET` requests are supported. Responses include `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## Notes

- Coordinates and descriptions are bundled sample guide data — verify before relying on them for navigation.
- Directions are handed off to Google Maps; routes are not calculated or cached by this app.
- Nearby listings are sorted from the bundled catalog using the device's last known location; they are not live nearby search.

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
