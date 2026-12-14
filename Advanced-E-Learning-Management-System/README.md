# EduFlow — Advanced E-Learning Management System

EduFlow is a responsive, Java-served course marketplace prototype with dedicated student, instructor, and administrator workspaces. The browser experience includes a searchable course catalog, lesson progress, quizzes, assignment submissions, certificates, instructor course creation and earnings, course approval, payment records, messaging, and CSV report export.

## Run locally

Requirements: JDK 17 or newer.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port.

The Java server uses only the JDK (`jdk.httpserver`) and serves the static application and course catalog. The UI stores demo interactions in the current browser's local storage; use **Reset demo data** in the admin area to restore the starter state. No payment is processed and no real authentication is configured.

## Included modules

- **Marketplace:** searchable, category-filtered published courses, course detail, reviews, and free or paid demo enrollment.
- **Student:** learning dashboard, lesson progress tracking, timed quiz experience, assignment submission, certificates with verification IDs, payment history, and messages.
- **Instructor:** course drafting and submission for approval, curriculum/lesson overview, student progress, and earnings summary.
- **Administrator:** course approvals, demo user and payment overviews, management actions, and CSV reporting.

This is a self-contained prototype, not a production learning platform. Durable user accounts, file/video storage, payment-provider integration, and server-side authorization require production infrastructure.
