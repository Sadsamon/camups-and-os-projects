# Campus: a school management web application

Campus is a web application for a small school. It has three kinds of users, each with their own pages and permissions: the headmaster, teachers and students. I built it as my Jakarta EE course project, starting from a supplied starter and extending it with accounts, roles, an approval process for teachers, marks and announcements.

**Technology:** Java 21, Jakarta EE 11 (JAX-RS, CDI, JPA, Servlet, JSP, Jakarta Security), Open Liberty, an H2 SQL database, and plain HTML, CSS and JavaScript for the pages. There is no front-end framework and no build step for the pages.

---

## 1. What it does

| Role | How the account is created | What this person can do |
|---|---|---|
| **Headmaster** (administrator) | One account exists from the first start | Adds, edits and deletes students (with their login), approves or rejects teacher sign-ups, disables, enables, resets and deletes teachers, creates and manages classes and chooses each class's teacher, enrolls students, publishes and deletes school announcements |
| **Teacher** | Signs up on the website, then waits for the headmaster to approve the account | Sees only the classes assigned to them, the student list of each class, gives marks from 0 to 100, posts announcements for their own classes |
| **Student** | Created by the headmaster. Students cannot sign up themselves | Sees their own profile, classes, teachers, marks and announcements, and can change their own password |

Everyone can sign in, sign out and change their own password. A teacher who has signed up but is not yet approved is told that approval is pending when they try to sign in.

The permissions are enforced on the server, not only by hiding buttons. For example, a teacher cannot read the class list or give marks in another teacher's class, even by typing the address by hand.

## 2. How it is set up

### Layers

```
Browser (HTML, CSS, JavaScript)
   |  JSON over HTTP, session cookie
Filter + web.xml role rules + sign-in mechanism
   |
REST resources (JAX-RS)   and   one Servlet + JSP page
   |  @RolesAllowed and ownership checks
Services (CDI beans with transactions and input rules)
   |  JPA
Repositories  ->  H2 SQL database (a file in the data/ folder)
```

### Database tables

| Table | Main columns |
|---|---|
| `users` | username (unique), password hash, role, status (ACTIVE, PENDING, REJECTED, DISABLED), full name |
| `teachers` | name, email (unique), department, link to `users` |
| `students` | name, email (unique), major, link to `users` |
| `courses` | code (unique), title, optional teacher |
| `registrations` | student, course, semester, mark (0 to 100) |
| `announcements` | title, message, optional course (empty means the whole school), author, date |

The account (`users`) is kept separate from the person (`students`, `teachers`). The `status` column is what makes the teacher approval process possible: a new teacher is saved as PENDING and only ACTIVE accounts can sign in.

### Where things are

| Location | Purpose |
|---|---|
| `src/main/java/.../model` | JPA entities and the two enums (`Role`, `AccountStatus`) |
| `.../repository` | Database queries |
| `.../service` | Business rules, transactions, ownership checks |
| `.../rest` | REST resources (`Auth`, `Me`, `Admin*`, `Teacher`, `StudentSelf`), error handling, CSRF filter |
| `.../security` | Password hashing, identity store, sign-in mechanism, rate limiter |
| `.../startup` | First-start data: the headmaster account and a demo school |
| `.../web` | Security filter and the servlet behind the server-rendered student list |
| `src/main/webapp` | Pages for each role (`headmaster/`, `teacher/`, `student/`), `assets/` for CSS and JavaScript |
| `src/main/liberty/config/server.xml` | Open Liberty server configuration |
| `checks/` | Tests that run without Maven, and the end-to-end test script |
| `docs/` | Architecture notes and the test matrix |
| `run.sh` | One command to build and start the application |

### Security measures

* Passwords are never stored, only a salted PBKDF2-SHA256 hash with 210,000 rounds.
* Access is checked three times: `web.xml` rules, `@RolesAllowed` on each resource class, and ownership checks in the services.
* A wrong password and an unknown user get the same answer. The message "waiting for approval" is only shown when the password was correct.
* After 5 wrong attempts within 5 minutes, further sign-in attempts are refused for a while.
* The session cookie is `HttpOnly` and `SameSite=Lax`, and a new session id is created at sign-in.
* When the headmaster disables an account, its open session stops working at the next request.
* Requests that change data must carry the header `X-Requested-With`, which protects against forged requests from other websites.
* Strict `Content-Security-Policy`, no caching of private pages, and all text from the database is inserted into pages as plain text.
* No password is written in the source code.

## 3. How to run it

### What you need
* **GitHub Codespaces** (nothing to install), or
* your own computer with **JDK 21** and **Maven**.

### Start the application

```bash
cd campus-starter
bash run.sh
```

What happens:
1. On the first run, `run.sh` creates strong random passwords and saves them in the private file `.campus-secrets.env`. It prints them in a box at the top of the output. Copy them from there.
2. Maven then downloads what it needs, builds the project and starts Open Liberty. The first start takes several minutes. Later starts take about one to two minutes.
3. The application is ready when the output contains `Application campus-starter started`.
4. Leave that terminal open. It is the running server.

### Open it
* **On my own computer:** go to `http://localhost:9080/campus/`
* **In Codespaces:** open the **PORTS** tab, find port **9080**, tap the globe icon, then add `/campus/` to the end of the address. If port 9080 is not listed, choose **Add Port** and type `9080`. Open it in the normal browser tab. The small browser inside the editor cannot display it, because the application refuses to be shown inside another page.

### Sign in
Username `headmaster` with the password printed by `run.sh`. The demo accounts all share the second printed password:

| Account | Role | Note |
|---|---|---|
| `headmaster` | Headmaster | The administrator |
| `lee` | Teacher | Approved, teaches CS101 and CS205 |
| `pat` | Teacher | A pending sign-up, to practise the approval process |
| `ana`, `ben`, `mei`, `zoe`, `lan`, `omar` | Students | Demo students |

### Stop it
Press **Ctrl+C** in the terminal that is running the server. In Codespaces, also stop the codespace when I am finished so that I do not use up the free hours.

### Choose my own passwords
Do this before the first start, or after deleting the `data` folder. Passwords are only read when the accounts are created.

```bash
cd campus-starter
printf 'CAMPUS_ADMIN_PASSWORD=school123\nCAMPUS_DEMO_PASSWORD=school123\n' > .campus-secrets.env
bash run.sh
```

A password needs at least 8 characters with a letter and a digit. After the first start, the headmaster can change their password under the **My password** tab, and can reset any teacher's or student's password from the lists.

### Useful commands

| Command | What it does |
|---|---|
| `bash run.sh` | Build and start the application |
| `bash run.sh --reset` | Delete the database and the saved passwords, then start with new random passwords. **All data is lost** |
| `mvn -DskipTests package` | Build the WAR file only |
| `mvn test` | Run the JUnit tests |
| `bash checks/run-pure-java.sh` | 40 checks of the input rules and password hashing, no server needed |
| `pgrep -a java` | Show running Java programs (to check that a server is really stopped) |
| `pkill -f ws-server.jar` | Stop a server that was left running |
| `tail -n 50 target/liberty/wlp/usr/servers/defaultServer/logs/messages.log` | Show the end of the server log |

### Settings (environment variables)

| Variable | Meaning |
|---|---|
| `CAMPUS_ADMIN_PASSWORD` | Headmaster password for the first start. If it is missing or too weak, a random one is printed once in the server log |
| `CAMPUS_DEMO_PASSWORD` | Password of the demo teachers and students. Same rule |
| `CAMPUS_SEED_DEMO` | `false` starts with only the headmaster account and no demo school |
| `CAMPUS_DATA_DIR` | Folder of the database file. `run.sh` uses `data/` |
| `CAMPUS_KEYS_PASSWORD` | Optional. Password for the server's own signing key file (see Advice) |

## 4. Testing

| Test | What it covers | How to run |
|---|---|---|
| Pure Java checks | 40 checks of the input rules and password hashing | `bash checks/run-pure-java.sh` |
| JUnit tests | The same rules, as unit tests | `mvn test` |
| End-to-end test | 99 checks against a running server: sign-in, teacher approval, role separation, marks, create, update and delete, sessions, sign-in limit | see below |

To run the end-to-end test, start the application on a fresh database in one terminal (`bash run.sh --reset`), then in a second terminal:

```bash
cd campus-starter
set -a; . ./.campus-secrets.env; set +a
python3 checks/smoke_test.py
```

The last line should be `99 checks passed, 0 failed`. The test creates and deletes its own data and expects the untouched demo school, so use a fresh database each time.

On GitHub, the workflow **Jakarta project - build and test** runs the unit tests and the end-to-end test automatically after every change.

## 5. REST interface in short

| Area | Addresses | Who |
|---|---|---|
| Sign in, out, teacher sign-up | `POST /api/auth/login`, `/logout`, `/register-teacher` | everyone |
| Own account | `GET /api/me`, `POST /api/me/password` | signed in |
| Students | `/api/admin/students` (list, add, edit, delete, reset password, enable or disable) | headmaster |
| Teachers | `/api/admin/teachers` (list, add, approve, reject, disable, reset password, delete) | headmaster |
| Classes, enrollments | `/api/admin/courses`, `/api/admin/registrations` | headmaster |
| Announcements | `POST` and `DELETE /api/admin/announcements`, `GET /api/announcements` | headmaster writes, all read |
| Teaching | `/api/teacher/courses`, `.../roster`, `PUT .../registrations/{id}/grade`, class announcements | teacher |
| Student view | `/api/student/profile`, `/courses`, `/announcements` | student |

Errors use clear status codes: 401 not signed in, 403 wrong role or not your class, 400 invalid input, 409 duplicate or blocked by existing data, 429 too many sign-in attempts.

## 6. What I learned

* **Layering.** Keeping resources, services and repositories separate made every rule easy to find and to test. Business rules live in the services, never in the pages.
* **JPA relationships.** One-to-one links between accounts and people, many-to-one links between classes and teachers, and why a delete can be blocked by existing records.
* **Authentication and authorization are different things.** Signing in proves who I am. Permissions decide what I may do. I learned to check both at the door and again inside the business code, so that a teacher can only touch their own classes.
* **Password safety.** Hashing with a random salt, comparing in constant time, and answering identically for unknown users and wrong passwords.
* **Web security basics.** Session cookies, `SameSite`, forged cross-site requests, content security policy, and why text from a database must never be inserted into a page as HTML.
* **Testing at several levels.** Small checks for rules, then an end-to-end test that behaves like real users with separate sessions. The end-to-end test caught problems that reading the code did not.
* **Reading server logs.** Two real problems came from the logs (see Advice). Both looked like "wrong password" at first.
* **Automatic builds.** A workflow that builds the project and tests it on a clean machine after every change shows quickly whether the project depends on something only my own machine had.

## 7. Advice and troubleshooting

* **The first start is slow.** Maven downloads the Liberty server and its features once. After that it is much faster.
* **Sign-in says "Wrong username or password" and I am sure it is right.** Look at the server log. If it contains `LTPA configuration error`, the server has no password for its internal signing key file. `server.xml` already sets one (`keysPassword`), so make sure those two lines (`<ltpa .../>` and `<keyStore .../>`) are present. Without them even a correct password fails at the last step.
* **Too many attempts.** After 5 wrong passwords for one username, wait 5 minutes, or restart the server.
* **Two servers fighting over the port.** Starting the application twice makes the second one fail, or stops the first. Check with `pgrep -a java`, stop the old one with `pkill -f ws-server.jar`, wait a few seconds, then start again.
* **Data is kept between restarts** in the `data/` folder. `bash run.sh --reset` is the only command that deletes it. Do not use `--reset` when I want to keep my data.
* **Harmless messages.** A warning about a certificate when Maven checks a remote repository, and a warning about `MBean Server`, appear on every start and do not affect the application.
* **Use fictional data only.** The demo accounts use made-up addresses ending in `.invalid`. A classroom server like this has no backups, no email and no HTTPS of its own, so it should not hold real student information and should not be exposed to the public internet.

## 8. Limits and ideas for the future

Limits: no email notices, no password reset by email, no audit log, no backups, and the sign-in limit and the database file belong to a single server. Ideas for later: email notices for approvals, attendance, a timetable, a parent role, and a different database such as PostgreSQL.
