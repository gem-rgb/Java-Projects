# Rwandan-SQlite-Project — Student Registry

> **Category**: Local Databases (SQLite)  
> **Package**: `com.king.myrwandasqlitedatabaseapp`  
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application

## Overview

A lightweight offline database app originally built on Android SQLite (`rwandan_class` database, `students` table) for member/student registration, credential validation, record queries, and dialog feedback.

This repository now also ships a self-contained **web prototype** that recreates the same flow in the browser: a "PROCEEDING!!!" confirmation, a registration form with Kinyarwanda/English labels and validation, a searchable record list, delete-by-phone, and dialog-style confirmations — with records persisted in browser `localStorage` as the demo stand-in for SQLite.

## Web prototype features

- **Proceeding alert**: *Emeza ko ugenda (Proceed)* opens a YES/NO confirm dialog, mirroring `MainActivity`'s AlertDialog before `RegistrationActivity`.
- **Registration form**: name (`jina`), email (`arafa`), and phone (`simu`) fields with the same required-field checks — including the original rule that the phone number must be **10 characters or more** — plus a light email-format check. Errors show inline under each field.
- **Save / view / delete**: records are added, listed in a searchable table, and deleted per-row or by phone number — the same operations as the original `INSERT`/`SELECT`/`DELETE` logic.
- **Rwandan context**: UI labels are bilingual (Kinyarwanda + English), dialog titles keep the original tone (`SUCCESS!!!`, `EMPTY DATABASE!!!`), and `data/students.json` ships a few sample Rwandan names loadable via *Load sample records*.
- **AlertDialog-style modals**: success, empty-database, no-such-record, and delete confirmations use a modal dialog that mirrors the Android alert UX.
- **Offline demo storage**: records persist in `localStorage` under `rwandaregistry-records-v1`. No server writes occur — the Java server only serves static files and registry metadata.

## Run locally

Requirements: **JDK 17 or newer**.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static UI plus `data/students.json`. No build step or external services are required.

## Routes

| Route | Description |
| --- | --- |
| `/` | Web application (index.html) |
| `/styles.css`, `/app.js` | Static assets |
| `/api/health` | Health check, returns `{"status":"ok"}` |
| `/api/students` | Registry metadata + sample records (`data/students.json`) |

Only `GET` requests are supported. Responses include `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## Notes

- This is a demo: data lives in the browser profile, not a real database. Clearing site data resets it.
- The original schema (`students(jina VARCHAR, arafa VARCHAR, simu VARCHAR)`) is documented in `data/students.json`.

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
