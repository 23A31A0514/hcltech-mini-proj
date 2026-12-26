# QueueLess – REST API Documentation

Base URL: `http://localhost:8080`

Authentication uses a secure HTTP-only session cookie (`QUEUELESS_SESSION`, `SameSite=Lax`) created on login.

---

## 1. Public APIs

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/public/stats` | Returns active services, registered students, total appointments, completed count, active tokens |
| `GET` | `/api/services` | Returns all active campus services with live today count, waiting count, and currently serving token |
| `GET` | `/api/services/{id}` | Returns single service details |

## 2. Authentication APIs

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a new student account (`201 Created`, `409 Conflict` if duplicate email/student ID) |
| `POST` | `/api/auth/login` | Public | Student login (`ROLE_STUDENT` verified) |
| `POST` | `/api/auth/admin-login` | Public | Admin login (`ROLE_ADMIN` verified) |
| `POST` | `/api/auth/logout` | Any | Invalidates server session |
| `GET` | `/api/auth/me` | Authenticated | Returns currently authenticated user profile DTO (no password) |
| `POST` | `/api/auth/forgot-password` | Public | Safe generic password-reset guidance |

## 3. Student APIs (`ROLE_STUDENT`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/student/profile` | Fetch logged-in student's profile |
| `PUT` | `/api/student/profile` | Update full name, phone, department, year of study |
| `PUT` | `/api/student/password` | Change password (verifies current BCrypt password) |
| `GET` | `/api/student/dashboard` | Summary stats, active tokens, recent history, available services |

## 4. Appointment APIs

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/appointments/book` | `ROLE_STUDENT` | Book a new digital token (`serviceId`, optional `bookingDate`, optional `notes`) |
| `GET` | `/api/appointments/my` | `ROLE_STUDENT` | List all appointments belonging to the logged-in student |
| `GET` | `/api/appointments/{id}` | Owner or `ADMIN` | Fetch a single appointment with live wait estimate |
| `PUT` | `/api/appointments/{id}/cancel` | `ROLE_STUDENT` (Owner) | Cancel a `WAITING` appointment |

## 5. Queue Tracking APIs

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `GET` | `/api/queue/service/{serviceId}?date=YYYY-MM-DD` | Authenticated | Live queue state and waiting list for a service |
| `GET` | `/api/queue/my-position/{appointmentId}` | Owner or `ADMIN` | Student's position, currently serving token, people ahead, wait time, progress % |

## 6. Admin APIs (`ROLE_ADMIN`)

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/admin/dashboard` | KPIs, queue status per service, most-used service, recent appointments |
| `GET` | `/api/admin/services` | List all services (including inactive) |
| `POST` | `/api/admin/services` | Create a new campus service |
| `PUT` | `/api/admin/services/{id}` | Update service details or active flag |
| `DELETE` | `/api/admin/services/{id}` | Delete service (blocked if appointment records exist) |
| `GET` | `/api/admin/appointments?serviceId=&date=&status=&search=` | Filter & search all appointments |
| `POST` | `/api/admin/queue/{serviceId}/next?date=YYYY-MM-DD` | Call next `WAITING` token → `SERVING` (blocks multiple simultaneous `SERVING`) |
| `POST` | `/api/admin/appointments/{id}/complete` | Mark a `SERVING` appointment as `COMPLETED` |
| `POST` | `/api/admin/appointments/{id}/cancel` | Cancel an eligible (`WAITING` / `SERVING`) appointment |
| `GET` | `/api/admin/students?department=&search=` | Search/filter registered students |
| `GET` | `/api/admin/students/{id}` | View student details (never includes password) |
| `GET` | `/api/admin/students/{id}/appointments` | View appointment history for a student |
| `PUT` | `/api/admin/students/{id}/status` | Activate/deactivate student account (`{ "enabled": false }`) |
| `GET` | `/api/admin/analytics/daily?days=7` | Daily booking counts for Chart.js |
| `GET` | `/api/admin/analytics/services` | Service-wise booking counts for Chart.js |

## Sample Error Response

```json
{
  "timestamp": "2026-12-20T16:55:10",
  "status": 409,
  "error": "Conflict",
  "message": "You already have an active token for Examination Cell on 2026-12-20."
}
```
