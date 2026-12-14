# Java Projects Collection

A collection of **18 self-contained web apps and one DevOps toolkit**, all using the same Java 17 HTTP-server and HTML/CSS/JavaScript architecture. The apps use JSON demo data and browser `localStorage`; the toolkit includes a JDK-only cost dashboard and Java backup utility. The original Android and PHP sources remain as references, not as the runnable applications.

[![Java](https://img.shields.io/badge/Runtime-Java%2017-orange.svg)](https://www.java.com)
[![Frontend](https://img.shields.io/badge/Frontend-HTML%20%C2%B7%20CSS%20%C2%B7%20JavaScript-blue.svg)]
[![Storage](https://img.shields.io/badge/Persistence-JSON%20%2B%20localStorage-green.svg)]

---

## 📚 Project Catalog

| # | Project Name | Category | Key Features | Description |
|---|--------------|----------|--------------|-------------|
| 1 | [Accelerator-Automated-Google-Maps](./Accelerator-Automated-Google-Maps) | 📍 Maps & Location | SVG map, simulated GPS tracking, follow-mode camera | Live location tracker with random-walk simulation, accuracy/fix-age telemetry, landmark list, and optional real geolocation. |
| 2 | [Accelerator-Firebase-Storage-App](./Accelerator-Firebase-Storage-App) | ☁️ Media Gallery | Upload simulation, progress bars, grid/list views | "Accelerator Gallery" — media gallery with simulated cloud uploads and cross-tab sync (local demo data, no Firebase). |
| 3 | [Accelerator-Hardcoded-Location-Maps](./Accelerator-Hardcoded-Location-Maps) | 📍 Maps & Location | Searchable place catalog, favorites, recents | East African place guide with pin map, filters, saved/recent places, distances, and directions handoff. |
| 4 | [Accelerator-SQlite-App-With-Alert](./Accelerator-SQlite-App-With-Alert) | 💾 Local Registry | Validation, confirm dialogs, searchable records | Member registry recreating the original alert-dialog flows; records persist in localStorage. |
| 5 | [Advanced-E-Learning-Management-System](./Advanced-E-Learning-Management-System) | 📚 Education | Student/instructor/admin workspaces, quizzes, certificates | EduFlow — responsive e-learning marketplace with courses, quizzes, assignments, certificates, payments, and CSV reports. |
| 6 | [Android-Firebase-Database-App-with-Java](./Android-Firebase-Database-App-with-Java) | 👥 User Directory | CRUD, validation, simulated realtime sync | User profile directory with create/edit/delete, search, and stats (localStorage demo backend). |
| 7 | [Complete-Rwandan-Firebase-Project](./Complete-Rwandan-Firebase-Project) | 🎓 Student Portal | Demo auth, registration, profiles | Student information portal with login/register/password-reset simulation and admission-number validation. |
| 8 | [Custom-ListView-Accelerator-App](./Custom-ListView-Accelerator-App) | 📱 UI & Lists | Standard vs custom rows, ViewHolder pool | Side-by-side list rendering comparison with live view-recycling statistics. |
| 9 | [DevOps-Cloud-Toolkit](./DevOps-Cloud-Toolkit) | 🌩️ DevOps & Cloud | Java 17 dashboard and backup utility, Docker, Kubernetes, GitHub Actions | CloudScope cost dashboard (sample/local-export data) plus S3/GCS backup via the installed cloud CLI, CI/CD image publishing, and hardened k8s manifests. |
| 10 | [E-Learning-Management-System](./E-Learning-Management-System) | 📚 Education | Course marketplace, quizzes, admin approval | LearnSphere — full e-learning platform prototype derived from the original PHP/MySQL schema (PHP sources retained for reference). |
| 11 | [Firebase-Storage-App](./Firebase-Storage-App) | 🖼️ Media Gallery | Details view, context-menu actions, upload simulation | Storage gallery with image details, actions menu, and download tracking (localStorage demo data). |
| 12 | [Hotel-Management-Compose-App](./Hotel-Management-Compose-App) | 🏨 Hospitality | Bookings, KES invoices, housekeeping, pricing | Imena Hotel Manager — room search/booking, check-in/out, payments (M-PESA/Airtel), ops tasks, pricing estimates, booking outlook, helper, sentiment. |
| 13 | [Intents-Calculator-And-Website-App](./Intents-Calculator-And-Website-App) | 🛠️ Utilities | Scientific/matrix/set/DFA calculators, intents simulation | Intents Lab — calculator suite with faithful algorithm ports, live clock, simulated phone/SMS/email intents, and in-app demo pages. |
| 14 | [Jaza-Kikapu](./Jaza-Kikapu) | 🛒 E-Commerce | Shop, basket, checkout, donations | Shopping basket and community donation platform with order tracking (localStorage store). |
| 15 | [Jaza-Kikapu-Admin](./Jaza-Kikapu-Admin) | 🛒 Admin | Product CRUD, inventory photos, orders | Admin portal for the Jaza Kikapu shop with stock management and order status tracking. |
| 16 | [kiAndroid-Class-Recyclerview-Project](./kiAndroid-Class-Recyclerview-Project) | 📱 UI & Lists | Card lists, ViewHolder classes, search | RecyclerView-style card list with verify/delete actions and holder/bind statistics. |
| 17 | [Mass-Guest](./Mass-Guest) | 🪪 Guest Registry | Registration, check-in, photo placeholders | Event visitor registry with check-in flow, search/filter, and stats (localStorage demo data). |
| 18 | [Rwandan-SQlite-Project](./Rwandan-SQlite-Project) | 💾 Local Registry | Bilingual UI, validation, sample data | Kinyarwanda/English student registry preserving the original dialog titles and phone validation. |
| 19 | [Sudanese-Intents-Calculator-and-Website-App](./Sudanese-Intents-Calculator-and-Website-App) | 🛠️ Utilities | Calculator, intents simulation, web demo pages | Sudanese utility toolkit with calculator, simulated tel/SMS intents, and whitelist-restricted demo pages. |

---

## 🏛️ Domain Architecture

### 1. 📍 Maps & Location Services
- **[Accelerator-Automated-Google-Maps](./Accelerator-Automated-Google-Maps)**: Self-contained SVG map with simulated GPS random-walk tracking, accuracy telemetry, and follow-mode camera; optional real `navigator.geolocation` watch.
- **[Accelerator-Hardcoded-Location-Maps](./Accelerator-Hardcoded-Location-Maps)**: Searchable offline place guide for East African cities with favorites, recents, distance filtering, and navigation handoff.

### 2. ☁️ Cloud-Style Apps (local demo backends)
The original Firebase apps now run on JSON seed data plus `localStorage`; every page labels itself as a local demo and no real Firebase project is required.
- **[Complete-Rwandan-Firebase-Project](./Complete-Rwandan-Firebase-Project)**: Demo authentication lifecycle with login, registration, password reset, and student CRUD.
- **[Android-Firebase-Database-App-with-Java](./Android-Firebase-Database-App-with-Java)**: User account CRUD with live list updates across browser tabs.
- **[Firebase-Storage-App](./Firebase-Storage-App)** & **[Accelerator-Firebase-Storage-App](./Accelerator-Firebase-Storage-App)**: Gallery apps with simulated upload progress, details views, and context-menu actions.
- **[Mass-Guest](./Mass-Guest)**: Visitor check-in registry with photo placeholders and status tracking.

### 3. 💾 Offline Registries & Local Persistence
- **[Accelerator-SQlite-App-With-Alert](./Accelerator-SQlite-App-With-Alert)** & **[Rwandan-SQlite-Project](./Rwandan-SQlite-Project)**: Record registries recreating the original alert-dialog UX with validation, search, and `localStorage` persistence.

### 4. 🛒 Commerce & Administration
- **[Jaza-Kikapu](./Jaza-Kikapu)**: Storefront with catalog, basket stock checks, simulated M-PESA/card/cash checkout, order tracking, and donation campaigns.
- **[Jaza-Kikapu-Admin](./Jaza-Kikapu-Admin)**: Admin console for products, inventory-photo placeholders, and order/item status management — shares state with the storefront via a common `localStorage` key.

### 5. 📱 UI Patterns & List Architectures
- **[Custom-ListView-Accelerator-App](./Custom-ListView-Accelerator-App)**: Compares plain vs custom row rendering with a real scroll-windowed ViewHolder pool and live recycling stats.
- **[kiAndroid-Class-Recyclerview-Project](./kiAndroid-Class-Recyclerview-Project)**: Card-based lists implemented with literal `RecyclerAdapter`/`ViewHolder` JS classes.

### 6. 🛠️ Utilities, Intents & Web Integration
- **[Intents-Calculator-And-Website-App](./Intents-Calculator-And-Website-App)** & **[Sudanese-Intents-Calculator-and-Website-App](./Sudanese-Intents-Calculator-and-Website-App)**: Calculator suites (scientific/matrix/set/DFA ports), live clock, simulated telephony/SMS/email/share intents, and in-app demo pages instead of native WebView.

### 7. 🏨 Hospitality & Hotel Operations
- **[Hotel-Management-Compose-App](./Hotel-Management-Compose-App)**: Hotel ops suite — room search/recommendations, reservations, check-in/out, KES invoices, M-PESA/Airtel payment records, housekeeping/maintenance, pricing estimates, 30-day booking outlook, hotel helper FAQ, and review sentiment.

### 8. 📚 Education Platforms
- **[Advanced-E-Learning-Management-System](./Advanced-E-Learning-Management-System)**: EduFlow marketplace with student, instructor, and admin workspaces, quizzes, assignments, certificates, and CSV reporting.
- **[E-Learning-Management-System](./E-Learning-Management-System)**: LearnSphere — course marketplace with discovery, learning paths, quizzes, assignments, certificates, instructor studio, admin approvals, and messaging (derived from the original PHP/MySQL schema).

### 9. 🌩️ DevOps & Cloud Delivery
- **[DevOps-Cloud-Toolkit](./DevOps-Cloud-Toolkit)**: CloudScope Java 17 cost dashboard (sample data or local JSON export), Java S3/GCS backup utility with GitHub OIDC scheduled backups, container image CI/CD, and hardened Kubernetes manifests.

---

## 🚀 Getting Started

### Prerequisites
- **JDK 17 or newer** — every app is a single-file Java server using only `jdk.httpserver`; no Maven, Gradle, or npm is needed for the web apps.
- **AWS CLI or Google Cloud CLI** — optional, only for uploading real backups from the DevOps toolkit. Sample dashboard data works without cloud credentials.
- **Docker** (optional) — for the DevOps-Cloud-Toolkit container image.

### Running an App
Each project folder is independent. On Windows, double-click `start.bat` or run:

```powershell
java --add-modules jdk.httpserver src\main\java\<ServerName>.java
```

Then open `http://localhost:8080` (set `PORT` to change it). Each project's `README.md` lists its exact server class, API routes, and features.

The original Android (Gradle) and PHP sources remain in each project folder as reference material; they are not built or required to run the web apps.

---

## 📄 License
This repository is maintained under the [gem-rgb](https://github.com/gem-rgb) GitHub organization.
