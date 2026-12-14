# kiAndroid-Class-Recyclerview-Project — RecyclerView Demo

> **Category**: UI Components & Lists  
> **Package**: `com.king.myacceleratorrecyclerviewapp`  
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application

## Overview

An Android app demonstrating best practices for high-performance list rendering with `RecyclerView`, `CardView`, custom item view holders, and Glide image loading — a card list of people with click, verify, and delete actions.

This repository now also ships a self-contained **web prototype** that recreates the pattern in the browser: a `RecyclerAdapter`-style JS adapter that creates `ViewHolder`s once and rebinds them via `onBindViewHolder`, rendering `CardView`-style cards for the same 15-person dataset.

## Web prototype features

- **RecyclerView adapter pattern in JS**: a literal `RecyclerAdapter` class with `onCreateViewHolder()` / `onBindViewHolder()` / `setData()` (≈ `notifyDataSetChanged`), plus a `PersonViewHolder` that caches child element references once — the same structure as `CustomAdapter.java`.
- **Card-based list**: each person renders as a `CardView`-style card with avatar initials (replacing Glide photos — no image assets needed), name, phone, and a status badge.
- **Item actions**: card click, **Verify**, and **Delete** mirror `onItemClick` / `onVerifyClick` / `onDeleteClick` from the original activity; deleted cards can be restored via the *Show deleted* toggle.
- **Live adapter stats**: the header shows *cards*, *holders created*, and *total binds* so you can see view holders being reused instead of recreated.
- **Search**: filter the grid by name or phone number.
- **Persistence**: verified/deleted state survives reloads via `localStorage` (`recyclerview-demo-v1`); *Reset demo* restores the starter state.

## Run locally

Requirements: **JDK 17 or newer**.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static UI plus `data/people.json`. No build step, npm, Gradle, or external services are required.

## Routes

| Route | Description |
| --- | --- |
| `/` | Web application (index.html) |
| `/styles.css`, `/app.js` | Static assets |
| `/api/health` | Health check, returns `{"status":"ok"}` |
| `/api/people` | People dataset (`data/people.json`) |

Only `GET` requests are supported. Responses include `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

## Notes

- All 15 dataset entries match the original `MainActivity` contact list.

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
