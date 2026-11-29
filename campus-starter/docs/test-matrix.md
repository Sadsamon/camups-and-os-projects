# Test matrix

All checks below are automated in `checks/smoke_test.py` (99 checks) and were run against a real Open Liberty 26.0.0.11 server on a fresh database. Run it yourself with the steps in the README and record your own result in the last column.

| Area | Check | Expected | Your result |
|---|---|---|---|
| Public | `/index.html`, `/login.html`, `/register.html` open | 200 | ____ |
| Protection | `/api/me` and `/api/admin/overview` without sign-in | 401 | ____ |
| Protection | `/headmaster/index.html` without sign-in | redirect to login page | ____ |
| Sign-in | wrong password; unknown user | 401 `BAD_CREDENTIALS` (identical) | ____ |
| Teacher sign-up | valid sign-up | 201, status PENDING | ____ |
| Teacher sign-up | weak password; duplicate username; duplicate email | 400; 409; 409 | ____ |
| Approval | pending teacher signs in | 403 `PENDING_APPROVAL` | ____ |
| Approval | headmaster approves, teacher signs in | 200, role TEACHER | ____ |
| Approval | headmaster rejects, teacher signs in | 403 `REJECTED` | ____ |
| Students | headmaster creates student with login; duplicate email or username | 201; 409 | ____ |
| Roles | student calls headmaster API, teacher API, student list, list page | 403 | ____ |
| Roles | teacher calls headmaster API or student API | 403 | ____ |
| Classes | create with approved teacher; with rejected teacher | 201; 409 | ____ |
| Marks | teacher marks own student; mark 101; other teacher's student or roster | 200; 400; 403 | ____ |
| Student view | student sees own mark and teacher | 200 with the mark | ____ |
| Announcements | class announcement visible to enrolled student only | yes / no | ____ |
| Update | student and class updated, values normalised | 200 | ____ |
| Delete | student or class with enrollments | 409 | ____ |
| Delete | after removing the enrollment | 204 | ____ |
| Sessions | disabled account: open session, new sign-in | 401; 403 `DISABLED` | ____ |
| Passwords | change own (wrong current / weak new / correct); headmaster reset | 400 / 400 / 204; 204 | ____ |
| CSRF | change request without `X-Requested-With` | 403 | ____ |
| Throttle | 6th wrong sign-in within 5 minutes | 429 | ____ |
| Sign-out | API after sign-out | 401 | ____ |
