# Verification status

| Aspect | Status | Evidence |
|---|---|---|
| Original starter as supplied | Found broken | On H2 2.5.x the tables were not created ("Table STUDENTS not found"); fixed with `MODE=LEGACY` in the JDBC URL |
| Java compilation (JDK 21, Liberty API jars) | Executed | All sources compile |
| Open Liberty 26.0.0.11 startup, JPA, CDI, JAX-RS, Servlet, JSP | Executed | Application starts; `CWWKZ0001I` in the log |
| End-to-end HTTP test | Executed | `checks/smoke_test.py`: 99 checks, 0 failed, on a fresh database |
| Pure-Java rule checks | Executed | `checks/run-pure-java.sh`: 40 checks passed |
| Pages in a real browser (Chromium, phone size, light and dark) | Executed | Sign-in, all headmaster tabs, add-student dialog, teacher roster, student page; no script errors |
| Maven build (`mvn verify`, `liberty:run`) | NOT executed | Maven and Maven Central were not available where this was built; the app was compiled with `javac` and deployed to the same Liberty runtime by hand |
| JUnit tests | NOT executed | Need Maven; the same rules are covered by the pure-Java check |
| `run.sh`, Codespaces devcontainer, GitHub Actions workflows | NOT executed | Syntax checked only; needs a real run on GitHub |
| WebSocket live page | NOT executed in a browser | The page connects and shows messages in principle; not exercised |
| Load, HTTPS, backups, accessibility audit | Not done | Out of scope for a classroom project |
