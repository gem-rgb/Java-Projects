# Accelerator-SQlite-App-With-Alert — Member Registry

> **Category**: Local Databases (SQLite)  
> **Package**: `com.king.myandroidacceleratorappthree`  
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application

## Overview

An offline persistence app originally built on Android SQLite (`SQLiteDatabase`, `Cursor`) performing CRUD operations on user records — name (`jina`), phone (`simu`), and email (`arafa`) — with input validation and interactive `AlertDialog` notifications.

This repository now also ships a self-contained **web prototype** that recreates the same flow in the browser: a "PROCEEDING ALERT!!!" confirmation, a registration form with inline validation, record listing/search, delete-by-phone, and dialog-style confirmations — with records persisted in browser `localStorage` as the demo stand-in for SQLite.

## Web prototype features

- **Proceeding alert**: the welcome screen's *Proceed to registration* button opens a YES/NO confirm dialog, mirroring `MainActivity`'s AlertDialog before launching `RegistrationActivity`.
- **Registration form**: name, phone, and email fields with the same required-field validation, plus a light email-format check; errors show inline under each field (the web equivalent of `EditText.setError`).
- **Save / view / delete**: records are added to the store, listed in a searchable table, deleted per-row or by phone number — the same operations as the original `INSERT`/`SELECT`/`DELETE` logic.
- **AlertDialog-style modals**: success, empty-database, no-such-record, and delete confirmations use a modal dialog that mirrors the Android alert UX.
- **Offline demo storage**: records persist in `localStorage` under `alertregistry-records-v1`. No server writes occur — the Java server only serves static files and catalog metadata.

## Run locally

Requirements: **JDK 17 or newer**.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static UI plus `data/registry.json`. No build step or external services are required.

## Routes

| Route | Description |
| --- | --- |
| `/` | Web application (index.html) |
| `/styles.css`, `/app.js` | Static assets |
| `/api/health` | Health check, returns `{"status":"ok"}` |
| `/api/registry` | Registry metadata (`data/registry.json`) |

Only `GET` requests are supported. Responses include `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## Notes

- This is a demo: data lives in the browser profile, not a real database. Clearing site data resets it.
- The original schema (`users(jina VARCHAR, simu VARCHAR, arafa VARCHAR)`) is documented in `data/registry.json`.

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
