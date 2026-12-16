# MediVoice – Patient Feedback & Complaint Management Portal

Java 21 · Spring Boot 3.3 · MySQL · HTML/CSS/JavaScript. Academic prototype — use **fictional data only**.

## Run it
1. **Database** – run `database/medivoice.sql` in MySQL Workbench / `mysql < database/medivoice.sql`.
2. **Credentials** – set environment variables (never commit them):
   - Windows PowerShell: `$env:DB_USERNAME="root"; $env:DB_PASSWORD="your-password"`
   - macOS/Linux: `export DB_USERNAME=root DB_PASSWORD=your-password`
3. **Start** – from the `backend/` folder (it serves `../frontend` too):
   - `mvn spring-boot:run` (or generate the Maven Wrapper and use `.\mvnw.cmd spring-boot:run`)
4. Open http://localhost:8080 — health check at `/api/home`.

## Demo accounts (created on first start by `DataSeeder`)
| Role | Email | Password |
|---|---|---|
| Admin | admin@medivoice.test | Admin@12345 |
| Staff | staff@medivoice.test | Staff@12345 |
| Patient | register one at `/register.html` | — |

Override with `MEDIVOICE_ADMIN_PASSWORD` / `MEDIVOICE_STAFF_PASSWORD`. Change or remove the seeder before any real use.

## Demo flow
Register patient → submit complaint (note tracking ID) → rate a department → sign in as admin → open complaint, assign to Demo Staff,
set IN_PROGRESS, send response → sign in as patient → track complaint → sign in as staff to see the assigned queue.

## Notes
- Frontend is served from the same origin as the API, so no CORS config is needed. Do not open the HTML files directly from disk.
- CSRF protection is on (cookie `XSRF-TOKEN` → header `X-XSRF-TOKEN`, handled in `frontend/js/api.js`).
- Schema is managed by the SQL script (`ddl-auto=none`); use Flyway for production.
- Not implemented yet: notifications (table exists), email/SMS, automated tests, CSV export.
