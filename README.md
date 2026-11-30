# School projects: Jakarta EE campus app and OS process simulator

Two course projects in one repository. Each one builds and tests itself on GitHub (see the **Actions** tab).

| Folder | Project | Language |
|---|---|---|
| `campus-starter` | School management with headmaster, teacher and student roles | Java, Jakarta EE 11, Open Liberty, H2 SQL |
| `os-process-simulator` | Process state transition simulator (7 states, 12 transitions) | C |

## Try them in GitHub Codespaces
1. Tap **Code**, then **Codespaces**, then **Create codespace on main**.
2. OS simulator: `cd os-process-simulator && make run`
3. Campus app: `cd campus-starter && bash run.sh`
   The terminal prints the headmaster and demo passwords. Open the **PORTS** tab and tap the globe icon next to port 9080, then add `/campus/` to the address.

More detail is in the README of each folder.

## Automatic tests
* **OS project - build and test**: compiles the C program and runs 395 checks plus the six tests from the brief.
* **Jakarta project - build and test**: builds the app, starts a real server and runs 99 end-to-end checks (sign-in, teacher approval, role separation, marks, create, update, delete).

Fictional demo data only. Passwords are never stored in this repository.
