# Campus Starter: school management with roles (Jakarta EE 11, Open Liberty, H2 SQL)

A small web application for a school with three kinds of people.

| Role | How the account is made | What the person can do |
|---|---|---|
| **Headmaster** (admin) | One account exists from the first start | Creates, edits and deletes students (with their login); approves or rejects teacher sign-ups; disables, re-enables, resets and deletes teachers; creates, edits and deletes classes and chooses each class's teacher; enrolls and removes students; publishes and deletes school announcements |
| **Teacher** | Signs up on the website, then waits for the headmaster to approve | Sees only the classes assigned to them, the roster of each, gives marks (0 to 100), posts announcements for their own classes |
| **Student** | Created by the headmaster. Students cannot sign up themselves | Sees own profile, classes, teachers, marks and announcements. Changes own password |

Everybody can change their own password. Nobody can see or change another role's area; this is enforced on the server, not only by hiding buttons.

## Run it (GitHub Codespaces, works from a phone)

1. Put the project in a GitHub repository (see "Put it on GitHub" below).
2. On the repository page tap **Code**, then **Codespaces**, then **Create codespace on main**. Wait until the editor opens (the first time takes a few minutes).
3. In the terminal at the bottom type:  `bash run.sh`
4. The terminal prints the headmaster password and the demo password. Write them down.
5. Wait for the line `CWWKZ0001I: Application campus-starter started`. Open the **PORTS** tab and tap the globe icon next to port **9080**. The sign-in page opens.

Sign in as `headmaster` with the printed password. Demo accounts: teacher `lee` (approved), teacher `pat` (a pending sign-up for you to approve), students `ana`, `ben`, `mei`, `zoe`, `lan`, `omar`, all with the printed demo password.

Run it on your own computer: install JDK 21 and Maven, then `bash run.sh`. Open http://localhost:9080/campus/

Start from scratch (new database, new passwords): `bash run.sh --reset`.

## Put it on GitHub from a phone

1. Create an empty repository on github.com.
2. **Add file > Upload files**: upload `campus-starter.zip` (a single file).
3. **Add file > Create new file**. Name it `.github/workflows/unpack-zip.yml` (typing the slashes creates the folders). Paste the content of `github-files/unpack-zip.yml` from the zip (open it in your file app), then **Commit changes**.
4. **Actions** tab > **Unpack a zip file** > **Run workflow** > type `campus-starter.zip` > **Run workflow**. After a minute the project files appear in the repository.
5. Optional automatic testing: create `.github/workflows/ci.yml` the same way, with the content of `github-files/jakarta-ci.yml`.

GitHub Pages cannot run this application (Pages only serves static files; this app needs a Java server and a database). Use Codespaces to operate it, and Actions to build and test it.

## How it works

```
Browser (HTML, CSS, JavaScript, no framework)
   |  JSON over HTTP, session cookie
REST resources (JAX-RS)  +  servlet filter  +  JSP list page
   |  role checks: web.xml, @RolesAllowed, ownership checks in services
Services (CDI, transactions, input rules)
   |  JPA
Repositories  ->  H2 SQL database (file in the data/ folder)
```

Sign-in: `POST /api/auth/login` checks the password against the `users` table (PBKDF2-SHA256, random salt, 210,000 rounds) and starts a session. The role becomes the container security role. Details are in `docs/architecture.md`.

| Part | Where |
|---|---|
| Sign-in mechanism and identity store | `security/CampusAuthMechanism.java`, `CampusIdentityStore.java` |
| Password hashing | `security/PasswordHasher.java` |
| Login, logout, teacher sign-up | `rest/AuthResource.java` |
| Headmaster API | `rest/Admin*Resource.java` (`/api/admin/...`) |
| Teacher API | `rest/TeacherResource.java` (`/api/teacher/...`) |
| Student API | `rest/StudentSelfResource.java` (`/api/student/...`) |
| Business rules | `service/` and `rules/InputRules.java` |
| Database tables | `model/` (entities) |
| First-start data (headmaster, demo school) | `startup/SeedService.java` |
| Pages | `src/main/webapp/` (`login.html`, `headmaster/`, `teacher/`, `student/`, `assets/`) |
| Server-rendered student list (Servlet, JSP) | `web/StudentPageServlet.java`, `WEB-INF/views/students.jsp` |

## Settings (environment variables)

| Variable | Meaning |
|---|---|
| `CAMPUS_ADMIN_PASSWORD` | Headmaster password for the first start. If missing or weak, a random one is printed once in the server log. |
| `CAMPUS_DEMO_PASSWORD` | Password of the demo teachers and students. Same rule. |
| `CAMPUS_SEED_DEMO` | `false` = start with only the headmaster account. |
| `CAMPUS_DATA_DIR` | Folder of the H2 database file. `run.sh` uses `data/`. |

`run.sh` creates the passwords for you and keeps them in `.campus-secrets.env`, which git ignores. Passwords are never stored in the source code. The headmaster password is only read when the headmaster account does not exist yet; to change it later, use **My password** in the app.

## Tests

| Command | What it checks |
|---|---|
| `bash checks/run-pure-java.sh` | 40 checks of input rules and password hashing, JDK only |
| `mvn test` | the same rules as JUnit tests |
| `python3 checks/smoke_test.py` | 99 end-to-end checks against a running server: sign-in, approval, role separation, grades, CRUD, sessions, throttling |

Run the end-to-end test on a fresh database: `bash run.sh --reset`, then in a second terminal  
`CAMPUS_ADMIN_PASSWORD=... CAMPUS_DEMO_PASSWORD=... python3 checks/smoke_test.py`  
(use the values from `.campus-secrets.env`).

## Security notes and limits

Done: password hashing, role checks on server and per object (a teacher cannot touch another teacher's class), no account listing on failed sign-in, sign-in attempt limit (5 wrong passwords in 5 minutes), session cookie `HttpOnly` and `SameSite=Lax`, new session id after sign-in, disabled accounts lose open sessions at the next request, forged cross-site requests refused (`X-Requested-With` header), strict Content-Security-Policy, `no-store` caching for private pages, text from the database is always inserted as text.

Not done (this is a classroom project): HTTPS (Codespaces provides it for the forwarded address; on your own computer use localhost only), email verification, password reset by email, audit log, backups, multi-server operation (the attempt limit and the H2 file are per server). Do not expose the application on the public internet as it is.

## Troubleshooting

* Page does not open in Codespaces: check the PORTS tab shows 9080; wait for the "Application ... started" log line.
* "Table not found" or database errors after an update: `bash run.sh --reset`.
* You lost the headmaster password: `bash run.sh --reset` (this deletes all data).
* Send me: the last 20 lines of the terminal, or the full red error message.

Fictional data only (`demo.invalid` e-mail addresses). Do not put real student information into a learning server.
