# Process State Transition Simulator (Operating Systems project)

A small command-line program in C (C11) that simulates the seven process states and
their 12 legal transitions. It does not create real Linux processes. It only keeps a
PID and a state for each simulated process and refuses every change that is not an
arrow in the supplied diagram.

## Build and run (Ubuntu 22.04 / WSL2 / Codespaces)

```bash
make            # compile  ->  build/simulator
make run        # start the menu
make test       # unit tests + the six tests from the brief
```

Plain compiler command, if you do not want `make`:

```bash
gcc -std=c11 -Wall -Wextra -D_POSIX_C_SOURCE=200809L -o simulator src/main.c src/process.c
./simulator
```

`./simulator --no-menu` shows only the prompts and results (shorter output).

## The menu

| Choice | Operation | Transitions it performs |
|---|---|---|
| 1 | Create process | new PID in NEW (PID must be unique, table holds 20) |
| 2 | Admit process | NEW -> READY_ACTIVE or READY_SUSPENDED (you choose A or S) |
| 3 | Dispatch process | READY_ACTIVE -> RUNNING, only if the CPU is idle |
| 4 | Request I/O | RUNNING -> BLOCKED_ACTIVE, CPU becomes idle |
| 5 | Complete I/O event | BLOCKED_ACTIVE -> READY_ACTIVE, BLOCKED_SUSPENDED -> READY_SUSPENDED |
| 6 | Suspend process | READY_ACTIVE or RUNNING -> READY_SUSPENDED, BLOCKED_ACTIVE -> BLOCKED_SUSPENDED |
| 7 | Activate process | READY_SUSPENDED -> READY_ACTIVE, BLOCKED_SUSPENDED -> BLOCKED_ACTIVE |
| 8 | Terminate process | RUNNING -> TERMINATED, CPU becomes idle |
| 9 | List processes | shows each PID, its state and the CPU |
| 10 | Show transition history | every accepted change, plus how many were rejected |
| 0 | Exit | |

## Rules the program enforces

* Only the 12 arrows of the diagram are allowed (table `LEGAL` in `src/process.c`).
* A rejected operation never changes any state, and the message says why.
* At most one process is RUNNING. A second dispatch is rejected while the CPU is busy.
* The CPU becomes idle when the running process requests I/O, is suspended or terminates.
* Activation does not run the process. It returns to an active state and must be dispatched.
* TERMINATED is final. PIDs are unique.

## Files

| File | Purpose |
|---|---|
| `src/process.h`, `src/process.c` | states, transition table, CPU rule, all operations (no input/output) |
| `src/main.c` | menu, reading input, printing results |
| `tests/unit_tests.c` | checks all 49 state pairs, every operation in every state, tests T1-T6 |
| `tests/scenarios/*.in / *.out` | the six tests from the brief replayed through the real program |
| `tests/run_scenarios.sh` | runs the scenarios and compares with the stored output |
| `Makefile` | `make`, `make run`, `make test`, `make clean` |
| `github-files/os-ci.yml` | GitHub Actions workflow (copy to `.github/workflows/`) |

## Test results

`make test` prints `395 checks, 0 failed` and `7 scenario(s) passed, 0 failed`.
The six brief tests T1-T6 are the files `tests/scenarios/T1_...` to `T6_...`;
the program output for each is stored next to it as `.out`.

## Put it on GitHub from a phone, then run it

1. Create an empty repository, then **Add file > Upload files** and upload `os-process-simulator.zip`.
2. **Add file > Create new file**, name it `.github/workflows/unpack-zip.yml` and paste the content of `github-files/unpack-zip.yml` (open it in the zip). Commit.
3. **Actions** tab > **Unpack a zip file** > **Run workflow** > type `os-process-simulator.zip`.
4. Create `.github/workflows/os-ci.yml` the same way with the content of `github-files/os-ci.yml`. Every push now builds and tests the program; open the run in the **Actions** tab to read the six transcripts.
5. To operate the program yourself: **Code > Codespaces > Create codespace**, then in the terminal type `make run`.

GitHub Pages cannot run a C program (it only serves static web pages).
