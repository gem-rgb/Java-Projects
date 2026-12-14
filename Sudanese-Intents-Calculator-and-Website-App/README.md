# Sudanese-Intents-Calculator-and-Website-App

> **Category**: Utilities & System Intents · **Package**: `com.wanyama.mycalculatorintentswebviewapp` · **Platform**: originally Android (Java) — now also a **web prototype**

A multi-screen productivity utility showcasing Android system integration: launching system actions (calling, texting, sharing, camera, STK/USSD), interactive math calculations, and in-app web browsing.

> The runnable demo is the Java-served web app described below. The original Android sources and layouts under `app/` are retained as reference and are **not** the active runtime.

## Web prototype features

- **Calculator** — two-operand arithmetic (+, −, ×, ÷) matching `CalculatorActivity`, including the "please fill this field" validation and a persisted calculation history (last 10 entries, stored in `localStorage`).
- **Simulated system intents** — buttons mirroring `IntentsActivity`: `ACTION_SENDTO` SMS (`smsto:`), `ACTION_SENDTO` email (`mailto:`), `ACTION_SEND` share (uses the Web Share API when available), `ACTION_DIAL`, `ACTION_CALL` (with the CALL_PHONE permission note), `MediaStore.ACTION_IMAGE_CAPTURE`, and the `com.android.stk` toolkit launch. Each action logs what the Android intent would do — nothing is actually invoked.
- **In-app web view** — an iframe "WebView" like `WebsiteActivity`, restricted to bundled demo pages (`/demo/home`, `/demo/sudan`) served by the same server. No external network access.

## Run guide (web prototype)

- **JDK 17** required. No other dependencies — the server uses only `com.sun.net.httpserver`.

```bat
start.bat
```

or:

```bat
java --add-modules jdk.httpserver src\main\java\SudaneseToolkitServer.java
```

Open <http://localhost:8080>. Set `PORT` to change the port.

## Routes

| Route | Purpose |
| --- | --- |
| `GET /` , `/index.html` | Single-page app |
| `GET /styles.css`, `/app.js` | Static assets |
| `GET /api/health` | `{"status":"ok"}` |
| `GET /demo/home`, `/demo/sudan` | Demo pages for the in-app web view |

Non-GET requests return 405; unknown routes return 404.

## Data & persistence

Calculator history persists in `localStorage` (key `sudanese-toolkit-history-v1`).

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

