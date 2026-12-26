# QueueLess – 44 Viva Questions & Beginner-Friendly Answers

---

## Section A: Java Fundamentals

**1. What are the four pillars of OOP?**
Encapsulation (hiding data inside private fields with getters/setters), Inheritance (reusing properties via `extends`), Polymorphism (same method name behaving differently), and Abstraction (hiding internal complexity behind interfaces/abstract classes).

**2. How is encapsulation used in QueueLess?**
All entity classes (`User`, `Appointment`, `CollegeService`) keep fields `private` and expose controlled getters and setters.

**3. What is the difference between a class and an object?**
A class is a blueprint (like `Appointment.java`); an object is a real instance created from it (like token `EXM-001` booked by Ananya).

**4. Which Java Collections are used in QueueLess?**
`List` (`ArrayList`) for ordered appointments and waiting queues, `Set` (`HashSet`) for unique user roles, and `Map` (`HashMap`, `LinkedHashMap`) for analytics grouping and JSON error responses.

**5. Why is `Set` used for `User.roles` instead of `List`?**
A `Set` prevents duplicate roles for the same user (e.g., a student cannot accidentally have `ROLE_STUDENT` twice).

**6. What is exception handling in Java?**
It handles runtime errors cleanly using `try`, `catch`, `throw`, and `throws` so the application doesn't crash. QueueLess uses `@RestControllerAdvice` in `GlobalExceptionHandler.java`.

**7. Checked vs unchecked exceptions?**
Checked exceptions (e.g., `IOException`) must be declared or caught at compile time. Unchecked exceptions (`RuntimeException`, like our `BusinessException`) occur at runtime and are caught globally by Spring.

**8. What is JDBC?**
Java Database Connectivity is the standard Java API used to connect to relational databases (like MySQL) and execute SQL queries. Hibernate/JPA uses JDBC underneath.

**9. What is the difference between `==` and `.equals()`?**
`==` compares object memory references (or primitive values). `.equals()` compares logical content (like comparing two strings or passwords).

**10. What is an enum and where is it used in QueueLess?**
An enum restricts a variable to fixed constants. We use `AppointmentStatus` (`WAITING`, `SERVING`, `COMPLETED`, `CANCELLED`) and `RoleName` (`ROLE_STUDENT`, `ROLE_ADMIN`).

---

## Section B: Spring Boot & Backend

**11. What is Spring Boot?**
A Java framework that simplifies building production-ready web apps and REST APIs using auto-configuration and an embedded Tomcat server.

**12. What is Dependency Injection (DI)?**
Instead of manually creating objects with `new`, Spring creates and injects dependencies automatically—for example, passing `UserRepository` into `AuthService`'s constructor.

**13. What is a REST API?**
Representational State Transfer API uses standard HTTP methods (`GET`, `POST`, `PUT`, `DELETE`) and JSON payloads so the frontend and backend can communicate cleanly.

**14. What is a Controller?**
A class annotated with `@RestController` that handles incoming HTTP requests, validates input (`@Valid`), calls the Service layer, and returns HTTP responses with status codes.

**15. What is a Service layer?**
Classes annotated with `@Service` containing business logic (like checking capacity, preventing duplicate bookings, and calculating queue positions).

**16. What is a Repository?**
An interface extending `JpaRepository` that provides ready-made CRUD and custom query methods for the database.

**17. What is JPA?**
Java Persistence API is a specification for mapping Java objects (Entities) to database tables (ORM – Object-Relational Mapping).

**18. What is Hibernate?**
Hibernate is the default ORM implementation of JPA used by Spring Data JPA to convert Java calls into MySQL SQL statements.

**19. What is Spring Security?**
A framework providing authentication (who are you?) and authorization (what are you allowed to access?).

**20. Why do we use BCryptPasswordEncoder?**
BCrypt is a one-way salted hashing algorithm. Even if someone steals the database, they cannot read the original plain-text passwords.

**21. What is a DTO and why use it?**
Data Transfer Object carries only required fields between client and server. It prevents exposing sensitive fields like `password` hashes from entities.

**22. What does `@Transactional` do?**
It wraps a method in a database transaction: either all database updates succeed together, or all are rolled back on error.

**23. What is `@RestControllerAdvice`?**
A global exception handler that intercepts exceptions from any controller and converts them into clean JSON error responses with proper HTTP codes.

**24. Difference between `401 Unauthorized` and `403 Forbidden`?**
`401` means the user is not logged in. `403` means the user IS logged in but lacks permission (e.g., a student trying to call `/api/admin/dashboard`).

**25. What does `@PreAuthorize("hasRole('ADMIN')")` do?**
It ensures Spring Security blocks any user without `ROLE_ADMIN` before the controller method runs.

---

## Section C: MySQL Database

**26. What is a Primary Key?**
A unique, non-null column (like `id`) that identifies every row in a table.

**27. What is a Foreign Key?**
A column referencing the primary key of another table (like `appointments.user_id` referencing `users.id`) to enforce referential integrity.

**28. What is a SQL JOIN?**
It combines rows from two or more tables based on a related column—for example, joining `users` and `user_roles` to find all students.

**29. What constraints are used in QueueLess?**
`PRIMARY KEY`, `FOREIGN KEY`, `UNIQUE`, `NOT NULL`, `DEFAULT`, and `CHECK` (for valid appointment statuses).

**30. What is Normalization?**
Organizing database tables to reduce duplicate data and anomalies. QueueLess follows 3NF by separating roles, users, services, counters, and appointments.

**31. What relationships exist in QueueLess?**
Many-to-Many between `users` and `roles` (via `user_roles`), One-to-Many from `users` to `appointments`, and One-to-Many from `services` to `appointments` and `token_counters`.

**32. What is an Index and why use one?**
An index speeds up `SELECT` and `WHERE` lookups—for example, `idx_appointments_service_date_status` makes live queue tracking very fast.

**33. How does QueueLess prevent SQL Injection?**
By using Spring Data JPA parameterized queries (`:serviceId`, `:search`), user input is never concatenated into raw SQL strings.

---

## Section D: QueueLess Project-Specific

**34. Explain QueueLess in one sentence.**
QueueLess is a Spring Boot and MySQL campus queue management system where students book digital tokens and track queues live while admins control service counters and monitor analytics.

**35. Why did you choose this project?**
Every college student wastes time standing in physical lines at the exam cell, library, or admin office. Building QueueLess solves a real campus problem while demonstrating full-stack Java engineering.

**36. How does student registration work?**
The frontend sends JSON to `POST /api/auth/register`. `AuthService` checks password confirmation, unique email, and unique student ID, hashes the password with BCrypt, assigns `ROLE_STUDENT`, and saves to MySQL.

**37. How does login work?**
`POST /api/auth/login` verifies the account is enabled, checks the user has `ROLE_STUDENT`, authenticates via Spring Security's `AuthenticationManager`, and creates a secure HTTP-only session cookie.

**38. How is the token number generated?**
Each service has a short code (e.g., `EXM`, `LIB`). Using the `token_counters` table per `(service_id, counter_date)`, we increment `last_sequence` and format it as `%s-%03d` (e.g., `EXM-001`). It automatically restarts at `001` on every new date.

**39. How is duplicate booking prevented?**
Before inserting, `AppointmentService` checks `existsByUserIdAndServiceIdAndBookingDateAndStatusIn` for `WAITING` or `SERVING`. If found, it throws `DuplicateResourceException` (`409 Conflict`).

**40. How is queue position calculated dynamically?**
`peopleAhead` counts all `WAITING` appointments with the same `service_id` and `booking_date` whose `token_sequence` is less than the student's `token_sequence`. Estimated wait = `peopleAhead × averageProcessingMinutes`.

**41. How does the admin call the next token?**
`POST /api/admin/queue/{serviceId}/next` first verifies no token is currently `SERVING` for that service and date, then picks the earliest `WAITING` token, changes its status to `SERVING`, and saves `servingAt`.

**42. How does Java connect to MySQL?**
Through `mysql-connector-j` (JDBC driver) configured in `application.properties` (`spring.datasource.url`, `username`, `password`) managed by Spring Boot's HikariCP connection pool.

**43. How does the frontend communicate with the backend?**
Using JavaScript's `fetch()` API wrapped in our reusable `QL` helper in `api.js`, sending and receiving JSON over HTTP REST APIs.

**44. What happens when two students book simultaneously?**
`TokenCounterRepository.findByServiceIdAndCounterDateForUpdate` applies a **`PESSIMISTIC_WRITE`** database lock (`SELECT ... FOR UPDATE`). One transaction finishes assigning `EXM-004` before the second reads `4` and receives `EXM-005`. No duplicate token can ever be created.
