# Intents-Calculator-And-Website-App

> **Category**: Utilities & System Intents · **Platform**: originally Android (Java) — now also a **web prototype**

A versatile utility suite: explicit navigation, implicit system intents (Dialer, SMS, Email, Share), a multi-mode mathematics studio, an embedded WebView browser, and a live clock.

> The runnable demo is the Java-served web app described below. The original Android sources, unit tests, and layouts under `app/` are retained as reference and are **not** the active runtime.

## Web prototype features

- **Basic calculator** — decimal arithmetic (+, −, ×, ÷, %) with chained operations.
- **Scientific calculator** — a faithful port of `ScientificCalculator.java`: expressions with `sin`, `cos`, `tan`, `asin`, `acos`, `atan`, `ln`, base-10 `log`, `sqrt`, `abs`, `exp`, `!`, `pi`, `e`, parentheses, `^`, unary signs, degree/radian toggle, and the same validation/error messages.
- **Calculation history** — the latest eight basic/scientific expressions and answers are stored in `localStorage`; tap an item to reload it into Scientific mode or clear the history.
- **Matrix calculator** — port of `MatrixCalculator.java`: add, subtract, multiply, transpose, determinant, inverse, RREF, rank, and `Ax=b` solving for matrices up to 8×8. Input format: semicolon-separated rows, comma-separated entries (`1,2;3,4`).
- **Set calculator** — port of `SetCalculator.java`: union, intersection, difference, symmetric difference, and subset test over comma-separated elements (`{a,b,c}`).
- **DFA simulator** — port of `AutomataSimulator.java`: define states, alphabet, start/accepting states, and `state,symbol->nextState` transitions; simulate a string and see the state path plus accept/reject.
- **Live clock** — ticking clock with date, 12/24-hour toggle, and time-zone display.
- **Simulated intents** — buttons that show what the Android implicit intents would do: `ACTION_DIAL`, `ACTION_CALL`, `ACTION_SENDTO` (SMS), `ACTION_SENDTO` (mailto), `ACTION_SEND` share (uses Web Share API when available), camera capture, and STK/USSD launch. Nothing is actually dialed or sent.
- **In-app browser** — an iframe "WebView" restricted to bundled demo pages (`/demo/home`, `/demo/about`) served by the same server.

## Run guide (web prototype)

- **JDK 17** required. No other dependencies — the server uses only `com.sun.net.httpserver`.

```bat
start.bat
```

or:

```bat
java --add-modules jdk.httpserver src\main\java\IntentsLabServer.java
```

Open <http://localhost:8080>. Set `PORT` to change the port.

## Routes

| Route | Purpose |
| --- | --- |
| `GET /` , `/index.html` | Single-page app |
| `GET /styles.css`, `/app.js` | Static assets |
| `GET /api/health` | `{"status":"ok"}` |
| `GET /demo/home`, `/demo/about` | Demo pages for the in-app browser panel |

Non-GET requests return 405; unknown routes return 404.

## Platform

This application runs on JDK 17 with a browser-based HTML, CSS, and JavaScript frontend. Any Android source under `app/` is historical reference only; Android Studio and Gradle are not part of the supported runtime. The app uses locally stored demo data and does not require external service credentials.

