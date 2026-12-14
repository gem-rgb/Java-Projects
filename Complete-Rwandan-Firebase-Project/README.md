# Complete Rwandan Firebase Project

> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application
> **Runnable app**: Java 17 single-file HTTP server + browser web prototype

## Overview

The original project was an Android school-record app built with Kotlin, Jetpack
Compose, Firebase Authentication, and Firebase Realtime Database: email/password
sign-in, registration, password reset, and student records that update in real
time.

The runnable version in this folder is now a **self-contained web prototype**:
a JDK-only Java HTTP server (`src/main/java/StudentPortalServer.java`) serves a
static frontend (`index.html`, `styles.css`, `app.js`) plus a JSON demo catalog
(`data/students.json`). All auth and student state lives in the browser's
`localStorage` — **Firebase is not used at runtime**.

The original Android sources under `app/` are kept unchanged as reference
material.

## Key Features (web prototype)

- Demo auth: sign in, register, and password-reset flows against localStorage
  accounts (demo account: `demo@school.rw` / `demo1234`)
- Student records CRUD with validation: required fields, phone format, and
  duplicate admission-number checks (mirroring the original rules)
- Profile management for the signed-in account
- Search/filter across name, admission number, class, and phone
- Stats row (students, classes, shown)
- Rwanda-inspired dark theme with blue/amber palette

## Getting Started

### Prerequisites
- **Java Development Kit**: JDK 17 or newer
- Any modern web browser

### Run
1. Double-click `start.bat`, or run:
   `java --add-modules jdk.httpserver src\main\java\StudentPortalServer.java`
2. Open <http://localhost:8080>
3. Set `PORT` to change the port (default `8080`).
4. Sign in with `demo@school.rw` / `demo1234`, or register a new account.

### Routes

| Route | Method | Description |
|---|---|---|
| `/`, `/index.html` | GET | Web UI (auth + portal) |
| `/styles.css` | GET | Stylesheet |
| `/app.js` | GET | Frontend logic |
| `/api/health` | GET | Health check (`{"status":"ok"}`) |
| `/api/students` | GET | Demo student records JSON |

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## License & Attribution

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
