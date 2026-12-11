# Smart Restaurant Table Reservation & Seating Management

## Startup

1. **PostgreSQL** running on `localhost:5433`, database `vibeathon_db` (see `backend/src/main/resources/application.properties`).
2. **Backend** (port 8080):

```powershell
cd c:\Users\stark\OneDrive\Desktop\Vibeathon\backend
.\mvnw.cmd spring-boot:run
```

On first start, **12 sample tables** are seeded when the `restaurant_tables` table is empty.

3. **Frontend** (port 5173):

```powershell
cd c:\Users\stark\OneDrive\Desktop\Vibeathon\frontend
npm run dev
```

Open the URL shown (e.g. `http://localhost:5173`).

## Architecture

| Layer | Location |
|-------|----------|
| React + Vite UI | `frontend/src/` — staff dashboard, floor plan, reservations, customer booking, waitlist |
| REST API | `backend/.../controller/*` |
| Business logic | `backend/.../service/*` — `TableAllocationService` uses **ArrayList**, **HashMap**, **LinkedList** for allocation / FIFO; **PostgreSQL** is source of truth |
| JPA entities | `RestaurantTable`, `Reservation`, `WaitlistEntry` |
| PostgreSQL | Hibernate `ddl-auto=update` |

## API endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/dashboard` | Summary counts |
| GET | `/api/tables` | All tables (floor plan) |
| GET | `/api/tables/{id}` | Table detail |
| POST | `/api/tables` | Create table |
| PUT | `/api/tables/{id}` | Update table (e.g. mark AVAILABLE after cleaning) |
| GET | `/api/reservations` | List (`?q=`, `?date=`) |
| GET | `/api/reservations/today` | Today’s list |
| GET | `/api/reservations/{id}` | Single reservation |
| POST | `/api/reservations` | Create (+ auto-assign smallest suitable table) |
| PUT | `/api/reservations/{id}` | Update |
| DELETE | `/api/reservations/{id}` | Cancel |
| POST | `/api/seating/assign/{reservationId}` | Body: `{ "tableId": n }` |
| PUT | `/api/seating/{reservationId}/seat` | Seat guests → table OCCUPIED |
| PUT | `/api/seating/{reservationId}/checkout` | Checkout → COMPLETED, table CLEANING |
| GET | `/api/waitlist` | Waiting guests (FIFO order) |
| POST | `/api/waitlist` | Add walk-in |
| PUT | `/api/waitlist/{id}/assign` | Assign next suitable table & seat |

Errors: `{ "message": "..." }`.

## Database schema (summary)

- **restaurant_tables**: `id`, `table_number`, `capacity`, `status`, `grid_row`, `grid_col`
- **reservations**: `id`, customer fields, `reservation_date`, `start_time`, `end_time`, `status`, `table_id` FK, `special_requests`, `created_at`
- **waitlist**: `id`, customer fields, `guest_count`, `arrival_time`, `status`, `created_at`

Overlap prevention: JPA query on reservations for same `table_id`, date, and time range (excludes CANCELLED/COMPLETED).

## Test scenarios

1. **Auto-assign**: Customer booking for 2 guests today → smallest 2-top assigned, status CONFIRMED.
2. **Overlap reject**: Two reservations same table, overlapping times → second request conflicts or PENDING/waitlist suggestion.
3. **Seat / checkout**: Seat CONFIRMED reservation → OCCUPIED; checkout → CLEANING; mark table AVAILABLE on Tables page.
4. **Waitlist FIFO**: Add two parties; assign second first → error; assign first → table allocated and seated.
5. **Cancel**: Cancel CONFIRMED reservation → table freed when no other active bookings.

## Known limitations

- Table `status` is physical state (not per-slot); time conflicts rely on reservation overlap queries.
- Default reservation window: **2 hours** if `endTime` omitted.
- No login/auth (hackathon MVP); legacy auth code remains in backend but UI uses restaurant app only.
- `FutureOrPresent` on reservation date uses server timezone.