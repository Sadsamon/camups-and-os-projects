/*
 * process.c - transition rules and the simulated CPU.
 *
 * Design in one sentence: every operation picks the target state from the
 * current state, and apply_transition() is the ONLY place that changes a
 * state; it first checks the transition table and the CPU rule.
 */
#include "process.h"

#include <stdarg.h>
#include <stdio.h>
#include <string.h>

static const char *const STATE_NAMES[STATE_COUNT] = {
    "NEW", "READY_ACTIVE", "READY_SUSPENDED", "RUNNING",
    "BLOCKED_ACTIVE", "BLOCKED_SUSPENDED", "TERMINATED"
};

/*
 * LEGAL[from][to] is true only for the 12 arrows of the diagram:
 *   1 NEW -> READY_ACTIVE                 7 RUNNING -> READY_SUSPENDED
 *   2 NEW -> READY_SUSPENDED              8 BLOCKED_ACTIVE -> BLOCKED_SUSPENDED
 *   3 READY_ACTIVE -> RUNNING             9 READY_SUSPENDED -> READY_ACTIVE
 *   4 RUNNING -> BLOCKED_ACTIVE          10 BLOCKED_SUSPENDED -> BLOCKED_ACTIVE
 *   5 BLOCKED_ACTIVE -> READY_ACTIVE     11 BLOCKED_SUSPENDED -> READY_SUSPENDED
 *   6 READY_ACTIVE -> READY_SUSPENDED    12 RUNNING -> TERMINATED
 */
static const bool LEGAL[STATE_COUNT][STATE_COUNT] = {
    /* to:                   NEW    R_ACT  R_SUS  RUN    B_ACT  B_SUS  TERM  */
    /* NEW               */ {false, true,  true,  false, false, false, false},
    /* READY_ACTIVE      */ {false, false, true,  true,  false, false, false},
    /* READY_SUSPENDED   */ {false, true,  false, false, false, false, false},
    /* RUNNING           */ {false, false, true,  false, true,  false, true },
    /* BLOCKED_ACTIVE    */ {false, true,  false, false, false, true,  false},
    /* BLOCKED_SUSPENDED */ {false, false, true,  false, true,  false, false},
    /* TERMINATED        */ {false, false, false, false, false, false, false}
};

void sim_init(Simulator *sim) {
    memset(sim, 0, sizeof *sim);
    sim->cpu_pid = IDLE_CPU;
}

const char *state_name(ProcessState state) {
    if ((int)state < 0 || state >= STATE_COUNT) return "UNKNOWN";
    return STATE_NAMES[state];
}

bool transition_allowed(ProcessState from, ProcessState to) {
    if ((int)from < 0 || from >= STATE_COUNT || (int)to < 0 || to >= STATE_COUNT) return false;
    return LEGAL[from][to];
}

Process *find_process(Simulator *sim, int pid) {
    for (int i = 0; i < sim->count; i++) {
        if (sim->table[i].pid == pid) return &sim->table[i];
    }
    return NULL;
}

/* ---- helpers that build a Result -------------------------------------- */

static Result reject(ProcessState state, const char *format, ...)
    __attribute__((format(printf, 2, 3)));

static Result reject(ProcessState state, const char *format, ...) {
    Result r;
    r.ok = false;
    r.old_state = state;
    r.new_state = state;               /* the state is unchanged on rejection */
    va_list args;
    va_start(args, format);
    vsnprintf(r.message, sizeof r.message, format, args);
    va_end(args);
    return r;
}

static Result reject_unknown(Simulator *sim, int pid) {
    sim->rejected_count++;
    return reject(NEW, "Rejected: PID %d does not exist.", pid);
}

/*
 * The single place where a state changes.
 *   1. The transition must be one of the 12 arrows.
 *   2. Entering RUNNING needs an idle CPU.
 *   3. Leaving RUNNING makes the CPU idle.
 */
static Result apply_transition(Simulator *sim, Process *p, ProcessState to, const char *operation) {
    ProcessState from = p->state;

    if (!transition_allowed(from, to)) {
        sim->rejected_count++;
        return reject(from, "Rejected: %s -> %s is not a legal transition.",
                      state_name(from), state_name(to));
    }
    if (to == RUNNING && sim->cpu_pid != IDLE_CPU) {
        sim->rejected_count++;
        return reject(from, "Rejected: the CPU is busy, process %d is RUNNING.", sim->cpu_pid);
    }

    if (to == RUNNING) sim->cpu_pid = p->pid;
    if (from == RUNNING) sim->cpu_pid = IDLE_CPU;
    p->state = to;

    if (sim->history_count < MAX_HISTORY) {
        HistoryEntry *h = &sim->history[sim->history_count++];
        h->pid = p->pid;
        h->from = from;
        h->to = to;
        h->operation = operation;
    }

    Result r;
    r.ok = true;
    r.old_state = from;
    r.new_state = to;
    snprintf(r.message, sizeof r.message, "OK: process %d  %s -> %s.",
             p->pid, state_name(from), state_name(to));
    return r;
}

/* Explain WHY an operation is not possible in the current state. */
static Result refuse(Simulator *sim, const Process *p, const char *operation, const char *hint) {
    sim->rejected_count++;
    return reject(p->state, "Rejected: cannot %s a process in %s. %s",
                  operation, state_name(p->state), hint);
}

/* ---- the operations --------------------------------------------------- */

Result create_process(Simulator *sim, int pid) {
    if (pid <= 0) {
        sim->rejected_count++;
        return reject(NEW, "Rejected: PID must be a positive number.");
    }
    if (find_process(sim, pid) != NULL) {
        sim->rejected_count++;
        return reject(NEW, "Rejected: PID %d already exists (PIDs must be unique).", pid);
    }
    if (sim->count >= MAX_PROCESSES) {
        sim->rejected_count++;
        return reject(NEW, "Rejected: the process table is full (%d processes).", MAX_PROCESSES);
    }
    Process *p = &sim->table[sim->count++];
    p->pid = pid;
    p->state = NEW;

    Result r;
    r.ok = true;
    r.old_state = NEW;
    r.new_state = NEW;
    snprintf(r.message, sizeof r.message, "OK: process %d created in state NEW.", pid);
    return r;
}

Result admit_process(Simulator *sim, int pid, bool suspended) {
    Process *p = find_process(sim, pid);
    if (!p) return reject_unknown(sim, pid);
    if (p->state != NEW)
        return refuse(sim, p, "admit", "Only a NEW process can be admitted.");
    return apply_transition(sim, p, suspended ? READY_SUSPENDED : READY_ACTIVE, "admit");
}

Result dispatch_process(Simulator *sim, int pid) {
    Process *p = find_process(sim, pid);
    if (!p) return reject_unknown(sim, pid);
    switch (p->state) {
    case READY_ACTIVE:
        return apply_transition(sim, p, RUNNING, "dispatch");
    case NEW:
        return refuse(sim, p, "dispatch", "Admit it first.");
    case READY_SUSPENDED:
        return refuse(sim, p, "dispatch", "Activate it first so it returns to READY_ACTIVE.");
    case RUNNING:
        return refuse(sim, p, "dispatch", "It is already using the CPU.");
    case BLOCKED_ACTIVE:
    case BLOCKED_SUSPENDED:
        return refuse(sim, p, "dispatch", "It is waiting for an event.");
    default:
        return refuse(sim, p, "dispatch", "TERMINATED is a final state.");
    }
}

Result request_io(Simulator *sim, int pid) {
    Process *p = find_process(sim, pid);
    if (!p) return reject_unknown(sim, pid);
    if (p->state != RUNNING)
        return refuse(sim, p, "request I/O for", "Only the RUNNING process can request I/O.");
    return apply_transition(sim, p, BLOCKED_ACTIVE, "request I/O");
}

Result complete_event(Simulator *sim, int pid) {
    Process *p = find_process(sim, pid);
    if (!p) return reject_unknown(sim, pid);
    switch (p->state) {
    case BLOCKED_ACTIVE:
        return apply_transition(sim, p, READY_ACTIVE, "complete event");
    case BLOCKED_SUSPENDED:
        return apply_transition(sim, p, READY_SUSPENDED, "complete event");
    default:
        return refuse(sim, p, "complete an event for", "The process is not waiting for an event.");
    }
}

Result suspend_process(Simulator *sim, int pid) {
    Process *p = find_process(sim, pid);
    if (!p) return reject_unknown(sim, pid);
    switch (p->state) {
    case READY_ACTIVE:
    case RUNNING:
        return apply_transition(sim, p, READY_SUSPENDED, "suspend");
    case BLOCKED_ACTIVE:
        return apply_transition(sim, p, BLOCKED_SUSPENDED, "suspend");
    case NEW:
        return refuse(sim, p, "suspend", "Admit it first (it can be admitted as suspended).");
    case READY_SUSPENDED:
    case BLOCKED_SUSPENDED:
        return refuse(sim, p, "suspend", "It is already suspended.");
    default:
        return refuse(sim, p, "suspend", "TERMINATED is a final state.");
    }
}

Result activate_process(Simulator *sim, int pid) {
    Process *p = find_process(sim, pid);
    if (!p) return reject_unknown(sim, pid);
    switch (p->state) {
    case READY_SUSPENDED:
        return apply_transition(sim, p, READY_ACTIVE, "activate");
    case BLOCKED_SUSPENDED:
        return apply_transition(sim, p, BLOCKED_ACTIVE, "activate");
    default:
        return refuse(sim, p, "activate", "Only a suspended process can be activated.");
    }
}

Result terminate_process(Simulator *sim, int pid) {
    Process *p = find_process(sim, pid);
    if (!p) return reject_unknown(sim, pid);
    if (p->state != RUNNING)
        return refuse(sim, p, "terminate", "Only the RUNNING process can exit.");
    return apply_transition(sim, p, TERMINATED, "terminate");
}
