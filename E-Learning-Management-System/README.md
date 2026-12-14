# LearnSphere — E-Learning Management System

LearnSphere is a responsive, Java-served course marketplace based on the separate original `learnsphere` SQL schema. Its dedicated student, instructor, and administrator workspaces include a searchable course catalog, lesson progress, quizzes, assignments, certificates, payment and refund workflows, course approvals, messaging, and CSV reporting.

## Run locally

Requirements: JDK 17 or newer.

On Windows, run `start.bat`, then open [http://localhost:8080](http://localhost:8080). Set the `PORT` environment variable to use another port.

`start.bat` launches `LearnSphereServer.java`, which uses only the JDK (`jdk.httpserver`) and serves the static application and course catalog. The interface stores demo interactions in the current browser's local storage; use **Reset demo data** in the admin area to restore the starter state. No real payment or cloud storage is configured.

## Included modules

- **Marketplace:** searchable, category-filtered published courses, course detail, reviews, and free or paid demo enrollment.
- **Student:** learning dashboard, lesson progress tracking, timed quiz experience, assignment submission, certificates with verification IDs, payment history, and messages.
- **Instructor:** course drafting and submission for approval, curriculum/lesson overview, student progress, and earnings summary.
- **Administrator:** course approvals, demo user and payment overviews, management actions, and CSV reporting.

`database/schema.sql` is retained as a domain-model reference and is not required to run the Java web prototype. This is a self-contained demo rather than a production learning platform: durable user accounts, file/video storage, payment processing, and server-side authorization require separate production infrastructure.
