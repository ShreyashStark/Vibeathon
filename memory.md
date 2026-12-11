# Vibeathon memory

## Project
- **SmartSeat** restaurant reservation app: React + Vite `frontend/` (5173), Spring Boot 4.0.1 / Java 21 `backend/` (8080). See `RESTAURANT.md`.
- Auth: BCrypt still used. Login returns an opaque session token (`auth_sessions`, 12 hours) linked to either `customer_id` or `staff_id`. Roles: CUSTOMER, STAFF, ADMIN. Customers cannot call staff APIs (403). Public register cannot create STAFF or ADMIN.
- Demo accounts created 2026-12-11: `ava.guest@example.com` (CUSTOMER), `sam.host@example.com` (STAFF), password `password123`.
- UI starts on the landing page. Staff floor and customer dashboard are behind login.
- Package: `com.stark.backend`. Existing hello API: `GET /api/hello`.
- Database: PostgreSQL `vibeathon_db` on `localhost:5433`, user `postgres`. Settings live only in `backend/src/main/resources/application.properties`. Do not change that connection.
- Schema is owned by Flyway: `backend/src/main/resources/db/migration/V1__normalize_restaurant_schema.sql`. `ddl-auto=validate` (Hibernate checks entities; it does not alter tables).
- Separate tables: `customers` and `staff`. Old `users` rows were copied and the `users` table was kept as an archive. Accounts that had no phone were stored as `0000000000` so the required-phone rule could be applied without deleting them.
- Passwords are BCrypt (`$2a$`). Public register creates customers only. First admin: `POST /api/auth/bootstrap-admin` (works only while no admin exists). Later staff: `POST /api/staff` as ADMIN.
- Login body may include `accountType`: `CUSTOMER` or `STAFF`. If that type has no row for the email, login uses the other table. A staff email works even when the form is left on Customer. Accounts: `ava.guest@example.com` (customer), `sam.host@example.com` (staff), password `password123`.
- Verified 2026-12-11 after migration: customer register, admin bootstrap `floor.admin@example.com`, staff create `new.host@example.com`, overlap exclusion `reservations_no_overlap`, waitlist FIFO. Test guest `schema.guest@example.com` also exists. Password for those new rows is `password123`.
- Table status values are AVAILABLE, OCCUPIED, CLEANING, INACTIVE. A confirmed booking stays on `reservations`. The floor shows RESERVED when `bookingHold` is true.
- `grid_row` and `grid_col` remain on `restaurant_tables` for the floor plan.
- No React Router. `App.jsx` switches login, register, and welcome with state.
- Do not add libraries unless the task needs them.

## Auth
- BCrypt comes from `spring-security-crypto` only. Full Spring Security is not enabled, so `/api/hello` stays public.
- `POST /api/auth/register` returns 201. `POST /api/auth/login` returns 200.
- Errors are `{ "message": "..." }`: 400 validation, 401 bad login, 409 duplicate email.
- Passwords are stored only as BCrypt hashes. API responses use `UserResponse` and never include the hash.
- The old `users` table is an archive. Login reads `customers` or `staff`.
- CORS is in `CorsConfig` for localhost, 127.0.0.1, 192.168.*, and 10.* on `/api/**`.
- Share URL on Wi-Fi "Stark Digital AP": `http://192.168.30.4:5173/`. Vite listens on 0.0.0.0:5173 and Spring Boot on 0.0.0.0:8080. Confirmed both respond on that IP. Firewall rules for 5173 and 8080 were not added because the admin prompt was canceled.
- Git: parent repo branch `dev` is pushed to `https://github.com/ShreyashStark/Vibeathon/tree/dev`. `application.properties` stays local (password). The inner `Vibeathon/` folder is its own repo on `main` and is not part of that commit.
- `api.js` calls `http://${window.location.hostname}:8080`, so another device uses this PC's backend.
- Same Wi-Fi only. Windows Firewall default inbound is Block. Allow Node.js and Java on Private networks if other devices cannot connect.
- After login, `WelcomePage` still calls `GET /api/hello`.
- `StatusBanner` scrolls itself into view when a message appears.
- Landing hero shows two photos: the dining room and a hotel pool (`photo-1566073771259-6a8506099945`). They sit side by side and stack on narrow screens.
- Customer booking loads tables for the chosen date and time. One table panel is open; clicking another opens that one. `slotStatus` is AVAILABLE, RESERVED, OCCUPIED, or CLEANING for that slot only. Registration name is letters and spaces; phone is exactly 10 digits. Password fields use an eye icon. Landing footer has copyright and host@smartseat.local. No phone number is stored in the app, so none was invented.
- Practice rows already in `users`: `learner.api@example.com` and `browser.learner@example.com` (password `password123`).
- Backend must be restarted after a pom change. `spring-boot:run` was restarted so BCrypt is on the classpath.

## Cursor / MCP (90-min Vibeathon workspace)
- Workspace: `Vibeathon/Vibeathon` — `.cursor/mcp.json` with **context7** (URL), **playwright** (npx), **supabase** (`envFile` → `.env` + `SUPABASE_ACCESS_TOKEN`).
- Rules: `.cursor/rules/vibeathon-90min.mdc` (always), `react-vite-supabase.mdc` (jsx/js/css).
- Reference: `vibeathon-setup.json`, `SETUP.md`, `npm run verify:setup`.
- Verified 2026-12-11: context7 reachable, playwright MCP + Chromium browsers OK; Supabase MCP package runs but user had no PAT yet.
- Hackathon stack target: React + Vite + Supabase (separate from parent Spring practice app in `../frontend` / `../backend`).
- Git: workspace repo root `Vibeathon/Vibeathon` (branch main). Removed accidental nested `Vibeathon/Vibeathon/Vibeathon/.git` (empty repo) — caused `does not have a commit checked out` on `git add .`. Parent `Desktop/Vibeathon` is a separate repo on `dev`; do not `git add .` there for inner folder without submodule or dropping inner `.git`.

## Files
- Entity `Customer`, `Staff`, `RestaurantTable`, `Reservation`, `WaitingList`. Old `User` entity removed. `users` table remains in PostgreSQL as an archive.
- DTOs: `RegisterRequest`, `LoginRequest`, `AuthResponse`, `UserResponse`, `ErrorResponse`.
- Frontend: `api.js`, `validation.js`, `pages/LoginPage.jsx`, `pages/RegisterPage.jsx`, `pages/WelcomePage.jsx`, `auth.css`.
