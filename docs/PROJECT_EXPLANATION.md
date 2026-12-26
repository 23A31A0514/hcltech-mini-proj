# QueueLess – Beginner-Friendly Project Explanation

This guide explains how every layer of **QueueLess** works in simple English so you can confidently understand and present it.

## 1. The Big Picture

Imagine a college office with a paper register. **QueueLess** replaces that register with three cooperating parts:

1. **Frontend (`src/main/resources/static/`)**: The web pages students and admins see in the browser (built with HTML5, CSS3, Bootstrap 5, JavaScript, and Chart.js).
2. **Backend (`src/main/java/com/queueless/`)**: A Spring Boot Java server running on `http://localhost:8080`. It validates requests, checks security, calculates queue positions, and generates tokens.
3. **Database (`queueless_db` in MySQL 8)**: Permanently stores users, roles, campus services, token counters, and appointments.

## 2. How Layers Connect (Clean Layered Architecture)

When a student clicks **Book Token**, the request flows cleanly through these layers:

- **JavaScript (`booking.js` + `api.js`)**: Calls `fetch('/api/appointments/book', { method: 'POST', ... })`.
- **Spring Security (`SecurityConfig.java`)**: Verifies the user is logged in and has `ROLE_STUDENT`.
- **Controller (`AppointmentController.java`)**: Receives JSON, checks `@Valid` input rules, calls the service.
- **Service (`AppointmentService.java`)**: Contains the business rules (active service check, duplicate booking check, daily capacity check, transactional token locking).
- **Repository (`AppointmentRepository.java`, `TokenCounterRepository.java`)**: Executes parameterized SQL queries via Hibernate/JPA.
- **Database (`MySQL`)**: Saves the new appointment row safely and returns the generated ID.

## 3. How Race-Free Token Generation Works

Suppose two students click **Book Token** for Examination Cell at the exact same millisecond.

1. Both transactions ask `TokenCounterRepository.findByServiceIdAndCounterDateForUpdate(serviceId, today)`.
2. This query uses **`LockModeType.PESSIMISTIC_WRITE`** (SQL `SELECT ... FOR UPDATE`).
3. Database locks that counter row for Student A first. Student B waits a few milliseconds.
4. Student A increments `last_sequence` from `3` → `4` and receives `EXM-004`, then commits.
5. Student B wakes up, sees `4`, increments to `5`, and receives `EXM-005`.
6. Plus, MySQL enforces a `UNIQUE` constraint on `(service_id, booking_date, token_number)` as an extra safety net.

## 4. How Live Queue Tracking Works

Queue position is **never hardcoded**. Every 10 seconds, `queue.js` calls `GET /api/queue/my-position/{appointmentId}`.

- **People Ahead** = Count of `WAITING` rows for the same `service_id` and `booking_date` where `token_sequence < my_token_sequence`.
- **Estimated Waiting Time** = `peopleAhead × service.averageProcessingMinutes`.
- `COMPLETED` and `CANCELLED` tokens are automatically excluded!

## 5. Why DTOs Are Used

We never return the `User` entity directly as JSON because it contains the BCrypt password hash. Instead, `DtoMapper` copies only safe fields into `AuthResponse` or `StudentSummaryResponse`.
