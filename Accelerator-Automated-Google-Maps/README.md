# Vehicle Tracking Algorithm — Nairobi Prototype

> **Category**: Location & Maps  
> **Stack:** Java 17 standard-library HTTP server; HTML/CSS/JavaScript browser application

## Overview

The browser prototype demonstrates vehicle tracking and route recommendations for Nairobi traffic. It uses H3 cells to index the vehicle's current location and its immediate neighbors, compares three locally simulated route estimates, and links the selected origin/destination to Google Maps for live navigation.

## Prototype features

- **H3 spatial indexing**: uses the open-source `h3-js` library from jsDelivr to display the resolution-8 cell and its k-ring-1 neighbors around the current position. An internet connection is needed to load the library.
- **Nairobi route estimates**: compares three illustrative routes using straight-line distance, fixed road multipliers, and simulated congestion. Route timing is measured in the browser and the fastest estimate is highlighted.
- **Google Maps handoff**: opens Google Maps directions for the selected destination. The prototype does not embed Google Maps tiles or receive Google live traffic data.
- **Vehicle tracking**: simulated movement starts in Nairobi CBD and is clearly labeled. The optional browser GPS flow needs permission and is local to the browser.
- **Notifications and feedback**: optional in-app/browser alerts on simulated route changes, plus a rating saved only in local browser storage.
- **M-Pesa subscription screen**: shows a prototype KES 99/month plan and validates Kenyan phone-number formatting. It does not send an STK push or take payment.

## Run locally

Requirements: **JDK 17 or newer**.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port, e.g. `set PORT=9090` before running. H3 cell rendering requires access to jsDelivr; route estimates and the rest of the interface work without it.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static UI plus `data/landmarks.json`. No Google Maps API key or M-Pesa credentials are used by this prototype.

## Routes

| Route | Description |
| --- | --- |
| `/` | Web application (index.html) |
| `/styles.css`, `/app.js` | Static assets |
| `/api/health` | Health check, returns `{"status":"ok"}` |
| `/api/landmarks` | Bundled Nairobi destination catalog (`data/landmarks.json`) |

Only `GET` requests are supported. Responses include `X-Content-Type-Options: nosniff` and `Cache-Control: no-store`.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. No user location, rating, or phone number is sent to the Java server.

## Notes

- Traffic, routes, and ETAs are illustrative only; they are not suitable for real-world navigation or dispatch decisions.
- Google Maps is an outbound directions link, not an embedded/live map integration.
- M-Pesa is not connected. A production integration needs a secure backend, Safaricom Daraja credentials, configured callback handling, and a confirmed subscription price.
- Real GPS requires browser geolocation support and user permission.

Maintained as part of the [Java-Projects](https://github.com/gem-rgb/Java-Projects) repository.
