# QueueLess – Step-by-Step Project Demonstration Script

Follow this smooth 7-minute script during your college project review or viva.

## Preparation (Before Presenting)
- Ensure MySQL 8 is running with `queueless_db` created (`database.sql`).
- Start Spring Boot: `mvn spring-boot:run`.
- Open **http://localhost:8080** in your browser.
- Have **MySQL Workbench** open in the background to show live tables.

---

## Demo Flow

1. **Landing Page** (`/index.html`)
   - Point out the Baby Pink + Dark Plum + Lavender SaaS design.
   - Scroll to **Live Stats Strip** and **Available Campus Services** — explain they load from `/api/public/stats` and `/api/services`.

2. **Register a New Student** (`/register.html`)
   - Click **Get Started**.
   - Register e.g. `Aarti Verma`, `CS2026045`, `aarti.verma@college.edu`, `9876543210`, Computer Science, 3rd Year, password `Student@123`.
   - Briefly mention validation (strong password, unique email & student ID, BCrypt hashing).

3. **Student Login** (`/login.html`)
   - Sign in with the newly registered email and password.
   - Point out the **Student Dashboard** greeting: `"Hello, Aarti Verma!"`

4. **Explore Available Services** (`/student/services.html`)
   - Show live waiting counts, average processing times, and remaining daily capacity.

5. **Book an Appointment** (`/student/booking.html`)
   - Select **Examination Cell** for today and enter a note (e.g., `Hall ticket verification`).
   - Click **Book Token** → show the generated digital token card (e.g., `EXM-005`).
   - Bonus wow-moment: try clicking **Book Token** again for the same service & date to demonstrate **duplicate booking prevention**!

6. **My Token & Live Queue Tracking** (`/student/my-token.html` & `/student/queue.html`)
   - Open the digital token card (mention the **Print Token** option).
   - Open **Live Queue** and show **Your Token**, **Currently Serving**, **People Ahead**, **Estimated Waiting Time**, progress bar, and the 10-second auto-refresh indicator.

7. **Log Out & Admin Login** (`/admin-login.html`)
   - Log out as student.
   - Open **Admin Login** and sign in with `admin@queueless.com` / `Admin@123`.

8. **Admin Dashboard** (`/admin/dashboard.html`)
   - Show the 6 live KPI cards and real **Chart.js** charts (Daily Bookings & Service Distribution).
   - Point out the most-used service dynamically computed from MySQL.

9. **Manage Services** (`/admin/services.html`)
   - Show the Edit modal and explain safe deletion (services with appointments cannot be deleted).

10. **View Appointments & Filters** (`/admin/appointments.html`)
    - Filter by **Examination Cell** or search for `Aarti` / token number.

11. **Queue Control — Call Next & Complete** (`/admin/queue-management.html`)
    - Select **Examination Cell**.
    - If a token is currently `SERVING`, click **Mark Completed** first (proving only one token serves at a time).
    - Click **Call Next Token** until Aarti's token becomes `SERVING`, then click **Mark Completed**.

12. **Return to Student Dashboard & History**
    - Log out of admin, log back in as Aarti.
    - Show updated **Completed** KPI card, **Appointment History**, and **My Profile**.

13. **Show MySQL Database Records**
    - In MySQL Workbench, run:
      ```sql
      USE queueless_db;
      SELECT id, full_name, student_id, email, LEFT(password, 20) AS bcrypt_prefix FROM users;
      SELECT token_number, status, booking_date, serving_at, completed_at FROM appointments ORDER BY id DESC LIMIT 10;
      SELECT * FROM token_counters;
      ```
    - Highlight the BCrypt hash (never plain text!), the sequential token numbers, and timestamps!
