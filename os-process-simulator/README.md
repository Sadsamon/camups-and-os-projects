# Process State Transition Simulator

A command-line program in C that simulates the life of operating system processes. I wrote it for my Operating Systems course project. It models seven process states and the twelve legal moves between them, and it refuses every move that is not on the diagram.

It does not create real Linux processes. It keeps a small table of simulated processes, each with a PID and a state, and it checks every change against the rules.

**Technology:** C (C11), GCC, Make. Developed for Ubuntu 22.04 (including WSL2 and GitHub Codespaces).

---

## 1. What it does

I can create processes and move them through their life using a menu. Each operation checks the process's current state:

* If the move is legal, the state changes and the program shows `old state -> new state`.
* If the move is not legal, the state stays exactly as it was and the program explains why.

The simulated CPU holds at most one running process, so a second dispatch is refused while the CPU is busy.

### The seven states

| State | Meaning |
|---|---|
| `NEW` | Created, not yet admitted |
| `READY_ACTIVE` | Ready, and may be chosen for the CPU |
| `READY_SUSPENDED` | Ready, but suspended, so it cannot be chosen yet |
| `RUNNING` | Using the simulated CPU |
| `BLOCKED_ACTIVE` | Waiting for an I/O event |
| `BLOCKED_SUSPENDED` | Suspended and also waiting for an event |
| `TERMINATED` | Finished. This state is final |

### The twelve legal transitions

| No. | From to | Caused by |
|---|---|---|
| 1 | `NEW` to `READY_ACTIVE` | Admit |
| 2 | `NEW` to `READY_SUSPENDED` | Admit as suspended |
| 3 | `READY_ACTIVE` to `RUNNING` | Dispatch (only if the CPU is idle) |
| 4 | `RUNNING` to `BLOCKED_ACTIVE` | Request I/O (CPU becomes idle) |
| 5 | `BLOCKED_ACTIVE` to `READY_ACTIVE` | I/O event completes |
| 6 | `READY_ACTIVE` to `READY_SUSPENDED` | Suspend |
| 7 | `RUNNING` to `READY_SUSPENDED` | Suspend the running process (CPU becomes idle) |
| 8 | `BLOCKED_ACTIVE` to `BLOCKED_SUSPENDED` | Suspend |
| 9 | `READY_SUSPENDED` to `READY_ACTIVE` | Activate |
| 10 | `BLOCKED_SUSPENDED` to `BLOCKED_ACTIVE` | Activate |
| 11 | `BLOCKED_SUSPENDED` to `READY_SUSPENDED` | I/O event completes while suspended |
| 12 | `RUNNING` to `TERMINATED` | Exit (CPU becomes idle) |

### Rules the program enforces

* Only the twelve transitions above are allowed. Everything else is rejected with a reason, and the state is not changed.
* At most one process is `RUNNING`. The CPU becomes idle when the running process requests I/O, is suspended or terminates.
* Activating a process does not run it. It returns to an active state and must be dispatched.
* `TERMINATED` is final.
* PIDs must be positive and unique. The table holds 20 processes and the history holds 200 changes.

## 2. How it is set up

### Files

| File | Purpose |
|---|---|
| `src/process.h` | The public interface: states, data structures, operations |
| `src/process.c` | The rules: transition table, CPU rule and every operation. It does no input or output |
| `src/main.c` | The menu: reading input safely, calling operations, printing results |
| `tests/unit_tests.c` | Automatic checks of the rules, without any menu |
| `tests/scenarios/` | Six test scripts (T1 to T6) plus a menu demo, each with its stored expected output |
| `tests/run_scenarios.sh` | Replays the scripts through the real program and compares the output |
| `Makefile` | Build, run and test commands |

### Design in short

* **One table holds the rules.** A 7 by 7 table of true and false values (`LEGAL`) says which moves exist. Nothing else decides legality.
* **One function changes states.** Every operation chooses a target state from the current state and then calls `apply_transition`. That function checks the table, checks the CPU rule, updates the state and records the change. Because there is only one place where a state changes, the rules cannot be bypassed by accident.
* **The rules do not print anything.** Each operation returns a `Result` (success or failure, old state, new state, message). The menu only prints it. This is why the rules can be tested without typing into a menu.
* **No dynamic memory.** Fixed-size arrays, so there are no leaks to hunt.
* **Safe input.** Numbers are read with `strtol` and checked, overlong lines are discarded, and end of input exits cleanly.

## 3. How to run it

### Build and start

```bash
cd os-process-simulator
make          # compile to build/simulator
make run      # start the menu
```

Without `make`:

```bash
gcc -std=c11 -Wall -Wextra -D_POSIX_C_SOURCE=200809L -o simulator src/main.c src/process.c
./simulator
```

Add `--no-menu` to hide the menu and see only the prompts and results, which gives shorter output:

```bash
./build/simulator --no-menu
```

In GitHub Codespaces I open the terminal and type the same commands. Everything needed (GCC and Make) is installed.

### The menu

| Choice | Operation |
|---|---|
| 1 | Create process |
| 2 | Admit process (asks whether to admit as active ready or suspended ready) |
| 3 | Dispatch process |
| 4 | Request I/O |
| 5 | Complete I/O event |
| 6 | Suspend process |
| 7 | Activate process |
| 8 | Terminate process |
| 9 | List processes (also shows the CPU) |
| 10 | Show the transition history |
| 0 | Exit |

### A short example session

1. Choose `1`, PID `1` to create process 1 (state `NEW`).
2. Choose `2`, PID `1`, then `A` to admit it as active ready.
3. Choose `3`, PID `1` to dispatch it. It is now `RUNNING`.
4. Create process 2, admit it, then try to dispatch it. It is refused because process 1 holds the CPU.
5. Choose `4`, PID `1` to request I/O. The CPU becomes idle, and process 2 can now be dispatched.
6. Choose `9` to list everything, `10` to see the history, and `0` to leave.

### Commands

| Command | What it does |
|---|---|
| `make` | Compile |
| `make run` | Compile and start the menu |
| `make test` | Run the unit tests and the six scenario tests |
| `make unit` | Unit tests only |
| `make scenarios` | Scenario tests only |
| `make update-golden` | Rewrite the stored expected outputs. Only use this after a change I made on purpose |
| `make clean` | Delete the `build` folder |

## 4. Testing

`make test` runs two kinds of tests.

**Unit tests (`tests/unit_tests.c`)** check the rules directly:
* all 49 pairs of states, confirming that exactly the 12 legal arrows are allowed;
* every operation in every state, confirming that a rejection changes nothing and that an accepted move is always one of the 12;
* the six tests from the project brief, written as code;
* extra rules: duplicate PIDs, a full table, unknown PIDs, and the CPU becoming idle in all three ways of leaving `RUNNING`.

Result: `395 checks, 0 failed`.

**Scenario tests (`tests/scenarios`)** type real input into the real program and compare its output with a stored file:

| Test | What it shows |
|---|---|
| T1 | Normal path: create, admit, dispatch, terminate |
| T2 | I/O path: running, request I/O, complete event |
| T3 | Suspend and activate: a suspended process cannot run until activated |
| T4 | Suspended and blocked: running, I/O, suspend, event completes, activate |
| T5 | CPU rule: a second dispatch is rejected while another process runs |
| T6 | Invalid operations: dispatching a `NEW` or a `TERMINATED` process, unknown or duplicate PIDs, bad input |
| menu demo | The full menu display |

Result: `7 scenario(s) passed, 0 failed`.

I also ran the program with the compiler's memory checkers, which found no errors:

```bash
gcc -std=c11 -g -fsanitize=address,undefined -D_POSIX_C_SOURCE=200809L -o /tmp/sim_check src/main.c src/process.c
/tmp/sim_check --no-menu < tests/scenarios/T6_invalid_operation.in
```

On GitHub, the workflow **OS project - build and test** compiles the program and runs all of this after every change, and prints the six transcripts in its log.

## 5. What I learned

* **A process is a state machine.** Seeing the seven states and the twelve legal moves as a table made the textbook diagram concrete.
* **Why "suspended" exists.** Suspending is separate from waiting, and activating a process does not run it. These are the points that are easy to confuse in an exam.
* **The CPU is a resource with one owner.** Enforcing "only one running process" showed me how the dispatcher and the states depend on each other.
* **Design for testing.** Separating the rules from the menu meant I could test every state and operation automatically, instead of typing the same inputs by hand.
* **Defensive C.** Checking every input, avoiding buffer overflows, and using the compiler's strict warnings and sanitizers.
* **Tests as a safety net.** Storing the expected output of each scenario means any later change that alters behaviour shows up immediately.

## 6. Advice

* **Warnings are errors here.** The Makefile compiles with `-Wall -Wextra -Wpedantic -Werror`. If I add code and the build stops on a warning, I fix the warning.
* **If `make test` shows a FAIL** for a scenario, the line differences are printed. If the change was intentional, run `make update-golden` and check the new `.out` files before keeping them.
* **For the report,** the stored outputs in `tests/scenarios/*.out` are the program's real output. I take screenshots of my own terminal while running `make test` and `make run`, so the evidence is mine.
* **Simulation, not scheduling.** The project is about states and legal transitions. It does not choose which process runs next. Scheduling algorithms such as round robin or priorities would be a natural extension.

Ideas for extending it: time slices, priorities, a ready queue that picks the next process automatically, and reading a script of operations from a file.
