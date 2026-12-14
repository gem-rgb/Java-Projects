# Custom-ListView-Accelerator-App — ListView Demo

> **Category**: UI Components & Lists  
> **Package**: `com.king.myacceleratorsimpledesigns`  
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application

## Overview

A comparative UI demonstration originally contrasting a standard Android `ArrayAdapter` list with a custom `BaseAdapter` + `ViewHolder` implementation for structured data (name, phone, photo). The app had three screens: a launcher, a simple list, and a custom list.

This repository now also ships a self-contained **web prototype** that renders the same comparison side by side in the browser — a plain text list versus a custom-styled list with a genuine row-recycling (ViewHolder) implementation.

## Web prototype features

- **Side-by-side comparison**: the same 15 contacts (from the original `CustomlistActivity` dataset) render as a simple `ArrayAdapter`-style text list and a custom adapter-style card list.
- **ViewHolder pattern in JS**: the custom list keeps a pool of row elements — child views are looked up once and cached (`_holder`, like `findViewById` in `getView()`), then rebound as you scroll. Only visible rows exist in the DOM.
- **Real recycling stats**: the header shows *views created* vs *binds*, so you can watch the pool stay small while scrolling — the web equivalent of `convertView` reuse.
- **Styled rows**: gradient avatar initials, name, phone number, and a "ViewHolder" badge replace the Android `item_layout.xml` rows.
- **Click feedback**: simple rows toast `"<name> clicked"`; custom rows toast `"Name is X and Phone is Y"` — matching the original `Toast` behavior.
- **Persistence**: the last clicked contact is remembered in `localStorage` (`listviewdemo-state-v1`).

## Run locally

Requirements: **JDK 17 or newer**.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static UI plus `data/contacts.json`. No build step or external services are required.

## Routes

| Route | Description |
| --- | --- |
| `/` | Web application (index.html) |
| `/styles.css`, `/app.js` | Static assets |
| `/api/health` | Health check, returns `{"status":"ok"}` |
| `/api/contacts` | Contact dataset (`data/contacts.json`) |

Only `GET` requests are supported. Responses include `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## Notes

- Photos in the original (`icon_yangu`, `img_one`, etc.) have no web equivalents without assets, so avatars are rendered as colored initials.

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
