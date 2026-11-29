# Architecture

## Database (H2, SQL, tables created by JPA)

```
users          id, username (unique), password_hash, role, status, full_name, created_at
teachers       id, name, email (unique), department, user_id -> users (unique)
students       id, name, email (unique), major, user_id -> users (unique, may be empty)
courses        id, code (unique), title, teacher_id -> teachers (may be empty)
registrations  id, student_id -> students, course_id -> courses, semester, grade (0-100 or empty)
                 unique (student, course, semester)
announcements  id, title, message, course_id -> courses (empty = whole school), author, created_at
```

`users.role` is HEADMASTER, TEACHER or STUDENT. `users.status` is ACTIVE, PENDING (teacher sign-up waiting), REJECTED or DISABLED. Only ACTIVE accounts can sign in.

## Who may call what

| Area | URL | Headmaster | Teacher | Student |
|---|---|---|---|---|
| Public | `/`, `/login.html`, `/register.html`, `/api/auth/*` | yes | yes | yes |
| Own account | `/api/me`, `/api/me/password` | yes | yes | yes |
| Class catalog, school announcements | `/api/courses`, `/api/announcements` | yes | yes | yes |
| Headmaster API and page | `/api/admin/*`, `/headmaster/*`, `/api/registrations` | yes | no | no |
| Teacher API and page | `/api/teacher/*`, `/teacher/*` | no | yes, own classes only | no |
| Student API and page | `/api/student/*`, `/student/*` | no | no | yes, own data only |
| All students list and server-rendered list page | `/api/students*`, `/pages/students` | yes | yes | no |

Three layers enforce this: security constraints in `web.xml`, `@RolesAllowed` on each resource class, and ownership checks in the services (for example `CourseService.requireOwned`). A student's own data is found from the signed-in account, never from an id sent by the browser.

## Flows

**Teacher sign-up:** register page -> `POST /api/auth/register-teacher` -> user (PENDING) + teacher rows -> the teacher tries to sign in and is told approval is pending (only when the password is right) -> headmaster approves in the Teachers tab (`POST /api/admin/teachers/{id}/status` with ACTIVE) -> the teacher can sign in.

**Student account:** headmaster adds a student in the Students tab; the server creates the student row and an ACTIVE user with the typed first password in one transaction. Students cannot register.

**Sign-in:** `POST /api/auth/login` -> rate limit -> password check -> status check -> `SecurityContext.authenticate` -> `CampusIdentityStore` -> session. Later requests are recognised from the session cookie (`@AutoApplySession`). `SecurityFilter` re-checks on every request that the account is still ACTIVE.

**Marks:** teacher -> `PUT /api/teacher/registrations/{id}/grade` -> `RegistrationService.grade` checks that the course belongs to this teacher -> student sees the mark under `/api/student/courses`.

## Decisions

* H2 file database so that data survives a restart; `MODE=LEGACY` is needed because the JPA provider writes the older H2 identity syntax (without it the tables are not created).
* Own small PBKDF2 class instead of a library: JDK only, easy to test, no dependency.
* Static pages with plain JavaScript and one stylesheet: no build tools, works on a phone, easy to read for a course.
* The original starter's REST endpoints (`/api/students`, `/api/courses`, `/api/registrations`, `/api/announcements`) keep their URLs; their access rules changed (students no longer list other students).
