/*
 * process.h - public interface of the seven-state process simulator.
 *
 * This is a pure state-machine simulation. It does not create real operating
 * system processes (no fork(), no kill()). It only stores a PID and a state and
 * checks every change against the transition table from the project brief.
 */
#ifndef PROCESS_H
#define PROCESS_H

#include <stdbool.h>

#define MAX_PROCESSES 20   /* fixed-size table, as the brief suggests          */
#define MAX_HISTORY   200  /* enough for a full demonstration                  */
#define IDLE_CPU      0    /* PIDs are positive, so 0 means "no process"       */

/* The seven states of the supplied diagram. */
typedef enum {
    NEW,                /* Create: created, not yet admitted                  */
    READY_ACTIVE,       /* Active Ready: may be selected for the CPU          */
    READY_SUSPENDED,    /* Suspended Ready: ready but not allowed to compete  */
    RUNNING,            /* Running: currently using the simulated CPU         */
    BLOCKED_ACTIVE,     /* Active Blocked: waiting for an event               */
    BLOCKED_SUSPENDED,  /* Suspended Blocked: suspended and still waiting     */
    TERMINATED,         /* Terminate: finished, final state                   */
    STATE_COUNT
} ProcessState;

typedef struct {
    int pid;
    ProcessState state;
} Process;

/* One accepted state change, kept for the optional history menu item. */
typedef struct {
    int pid;
    ProcessState from;
    ProcessState to;
    const char *operation;
} HistoryEntry;

typedef struct {
    Process table[MAX_PROCESSES];
    int count;
    int cpu_pid;                       /* PID that is RUNNING, or IDLE_CPU    */
    HistoryEntry history[MAX_HISTORY];
    int history_count;
    int rejected_count;                /* how many operations were refused    */
} Simulator;

/* Outcome of every operation. When ok is false the state was NOT changed. */
typedef struct {
    bool ok;
    ProcessState old_state;
    ProcessState new_state;
    char message[200];
} Result;

void         sim_init(Simulator *sim);
const char  *state_name(ProcessState state);
Process     *find_process(Simulator *sim, int pid);

/* Rows 1-12 of the transition table in Section 5 of the brief. */
bool         transition_allowed(ProcessState from, ProcessState to);

/* The nine core operations. */
Result create_process   (Simulator *sim, int pid);
Result admit_process    (Simulator *sim, int pid, bool suspended);
Result dispatch_process (Simulator *sim, int pid);
Result request_io       (Simulator *sim, int pid);
Result complete_event   (Simulator *sim, int pid);
Result suspend_process  (Simulator *sim, int pid);
Result activate_process (Simulator *sim, int pid);
Result terminate_process(Simulator *sim, int pid);

#endif /* PROCESS_H */
