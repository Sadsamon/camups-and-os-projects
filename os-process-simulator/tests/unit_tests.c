/*
 * unit_tests.c - checks the rules in process.c without any menu or input.
 *
 *  1. Exactly the 12 arrows of the diagram are legal (all 49 pairs checked).
 *  2. The six tests T1-T6 from the project brief.
 *  3. Every operation in every state: a rejection never changes anything and
 *     an acceptance is always one of the 12 arrows.
 *  4. Extra rules: unique PIDs, full table, unknown PID, CPU becomes idle.
 */
#include "process.h"

#include <stdio.h>
#include <string.h>

static int checks = 0;
static int failures = 0;

#define CHECK(condition)                                                       \
    do {                                                                       \
        checks++;                                                              \
        if (!(condition)) {                                                    \
            failures++;                                                        \
            printf("FAIL line %d: %s\n", __LINE__, #condition);                \
        }                                                                      \
    } while (0)

static bool state_is(Simulator *sim, int pid, ProcessState expected) {
    Process *p = find_process(sim, pid);
    return p != NULL && p->state == expected;
}

static int running_count(const Simulator *sim) {
    int n = 0;
    for (int i = 0; i < sim->count; i++) if (sim->table[i].state == RUNNING) n++;
    return n;
}

/* Test 1: only the 12 arrows of the supplied diagram are legal. */
static void test_transition_table(void) {
    static const ProcessState arrows[12][2] = {
        {NEW, READY_ACTIVE},            {NEW, READY_SUSPENDED},
        {READY_ACTIVE, RUNNING},        {RUNNING, BLOCKED_ACTIVE},
        {BLOCKED_ACTIVE, READY_ACTIVE}, {READY_ACTIVE, READY_SUSPENDED},
        {RUNNING, READY_SUSPENDED},     {BLOCKED_ACTIVE, BLOCKED_SUSPENDED},
        {READY_SUSPENDED, READY_ACTIVE},{BLOCKED_SUSPENDED, BLOCKED_ACTIVE},
        {BLOCKED_SUSPENDED, READY_SUSPENDED}, {RUNNING, TERMINATED}
    };
    int legal = 0;
    for (int from = 0; from < STATE_COUNT; from++) {
        for (int to = 0; to < STATE_COUNT; to++) {
            bool expected = false;
            for (int i = 0; i < 12; i++)
                if ((int)arrows[i][0] == from && (int)arrows[i][1] == to) expected = true;
            CHECK(transition_allowed(from, to) == expected);
            if (transition_allowed(from, to)) legal++;
        }
    }
    CHECK(legal == 12);
    CHECK(!transition_allowed(TERMINATED, NEW));
    CHECK(!transition_allowed((ProcessState)99, NEW));
    CHECK(strcmp(state_name(BLOCKED_SUSPENDED), "BLOCKED_SUSPENDED") == 0);
}

/* T1 Normal path: create, admit active, dispatch, terminate. */
static void test_t1_normal_path(void) {
    Simulator sim; sim_init(&sim);
    CHECK(create_process(&sim, 1).ok && state_is(&sim, 1, NEW));
    CHECK(admit_process(&sim, 1, false).ok && state_is(&sim, 1, READY_ACTIVE));
    CHECK(dispatch_process(&sim, 1).ok && state_is(&sim, 1, RUNNING));
    CHECK(sim.cpu_pid == 1);
    CHECK(terminate_process(&sim, 1).ok && state_is(&sim, 1, TERMINATED));
    CHECK(sim.cpu_pid == IDLE_CPU);
}

/* T2 I/O path: running, request I/O, complete event. */
static void test_t2_io_path(void) {
    Simulator sim; sim_init(&sim);
    create_process(&sim, 1); admit_process(&sim, 1, false); dispatch_process(&sim, 1);
    CHECK(request_io(&sim, 1).ok && state_is(&sim, 1, BLOCKED_ACTIVE));
    CHECK(sim.cpu_pid == IDLE_CPU);
    CHECK(complete_event(&sim, 1).ok && state_is(&sim, 1, READY_ACTIVE));
}

/* T3 Suspend and activate: a suspended process cannot run until activated. */
static void test_t3_suspend_activate(void) {
    Simulator sim; sim_init(&sim);
    create_process(&sim, 1); admit_process(&sim, 1, false);
    CHECK(suspend_process(&sim, 1).ok && state_is(&sim, 1, READY_SUSPENDED));
    Result r = dispatch_process(&sim, 1);
    CHECK(!r.ok && state_is(&sim, 1, READY_SUSPENDED));
    CHECK(activate_process(&sim, 1).ok && state_is(&sim, 1, READY_ACTIVE));
    CHECK(dispatch_process(&sim, 1).ok && state_is(&sim, 1, RUNNING));
}

/* T4 Suspended blocked: running, I/O, suspend, event completes, activate. */
static void test_t4_suspended_blocked(void) {
    Simulator sim; sim_init(&sim);
    create_process(&sim, 1); admit_process(&sim, 1, false); dispatch_process(&sim, 1);
    request_io(&sim, 1);
    CHECK(suspend_process(&sim, 1).ok && state_is(&sim, 1, BLOCKED_SUSPENDED));
    CHECK(complete_event(&sim, 1).ok && state_is(&sim, 1, READY_SUSPENDED));
    CHECK(activate_process(&sim, 1).ok && state_is(&sim, 1, READY_ACTIVE));

    /* The other way out of BLOCKED_SUSPENDED: activate while still waiting. */
    create_process(&sim, 2); admit_process(&sim, 2, false); dispatch_process(&sim, 2);
    request_io(&sim, 2); suspend_process(&sim, 2);
    CHECK(activate_process(&sim, 2).ok && state_is(&sim, 2, BLOCKED_ACTIVE));
}

/* T5 CPU rule: a second dispatch is rejected while another process runs. */
static void test_t5_cpu_rule(void) {
    Simulator sim; sim_init(&sim);
    create_process(&sim, 1); create_process(&sim, 2);
    admit_process(&sim, 1, false); admit_process(&sim, 2, false);
    CHECK(dispatch_process(&sim, 1).ok);
    Result r = dispatch_process(&sim, 2);
    CHECK(!r.ok && state_is(&sim, 2, READY_ACTIVE) && state_is(&sim, 1, RUNNING));
    CHECK(running_count(&sim) == 1 && sim.cpu_pid == 1);
    /* Once P1 leaves the CPU, P2 may run. */
    CHECK(request_io(&sim, 1).ok);
    CHECK(dispatch_process(&sim, 2).ok && sim.cpu_pid == 2);
}

/* T6 Invalid operation: dispatch a NEW or a TERMINATED process. */
static void test_t6_invalid_operation(void) {
    Simulator sim; sim_init(&sim);
    create_process(&sim, 1);
    Result r = dispatch_process(&sim, 1);
    CHECK(!r.ok && state_is(&sim, 1, NEW) && r.old_state == NEW && r.new_state == NEW);

    admit_process(&sim, 1, false); dispatch_process(&sim, 1); terminate_process(&sim, 1);
    r = dispatch_process(&sim, 1);
    CHECK(!r.ok && state_is(&sim, 1, TERMINATED));
    CHECK(!activate_process(&sim, 1).ok && !suspend_process(&sim, 1).ok);
    CHECK(!terminate_process(&sim, 1).ok && state_is(&sim, 1, TERMINATED));
}

/* Operation function pointers, so one loop can try every operation. */
typedef Result (*Operation)(Simulator *, int);
static Result op_admit_active(Simulator *s, int pid)    { return admit_process(s, pid, false); }
static Result op_admit_suspended(Simulator *s, int pid) { return admit_process(s, pid, true); }

/* Every operation in every state: refusals change nothing, accepts are legal. */
static void test_every_operation_in_every_state(void) {
    Operation operations[] = {
        op_admit_active, op_admit_suspended, dispatch_process, request_io,
        complete_event, suspend_process, activate_process, terminate_process
    };
    int operation_count = (int)(sizeof operations / sizeof operations[0]);
    int accepted = 0, rejected = 0;

    for (int state = 0; state < STATE_COUNT; state++) {
        for (int op = 0; op < operation_count; op++) {
            Simulator sim; sim_init(&sim);
            create_process(&sim, 1);
            sim.table[0].state = (ProcessState)state;
            if (state == RUNNING) sim.cpu_pid = 1;
            Simulator before = sim;

            Result r = operations[op](&sim, 1);
            CHECK(running_count(&sim) <= 1);
            if (r.ok) {
                accepted++;
                CHECK(transition_allowed(r.old_state, r.new_state));
                CHECK(sim.table[0].state == r.new_state);
                CHECK(sim.history_count == before.history_count + 1);
                CHECK((sim.cpu_pid == 1) == (sim.table[0].state == RUNNING));
            } else {
                rejected++;
                CHECK(sim.table[0].state == before.table[0].state);
                CHECK(sim.cpu_pid == before.cpu_pid);
                CHECK(sim.history_count == before.history_count);
                CHECK(strncmp(r.message, "Rejected:", 9) == 0);
            }
        }
    }
    CHECK(accepted == 12);        /* each of the 12 arrows is reached by exactly one operation */
    CHECK(rejected + accepted == STATE_COUNT * operation_count);
}

/* Extra rules that are not state arrows. */
static void test_extra_rules(void) {
    Simulator sim; sim_init(&sim);
    CHECK(create_process(&sim, 7).ok);
    CHECK(!create_process(&sim, 7).ok && sim.count == 1);       /* duplicate PID  */
    CHECK(!create_process(&sim, 0).ok && !create_process(&sim, -3).ok);
    CHECK(!dispatch_process(&sim, 99).ok);                      /* unknown PID    */
    CHECK(!admit_process(&sim, 99, false).ok);

    CHECK(admit_process(&sim, 7, true).ok && state_is(&sim, 7, READY_SUSPENDED));
    CHECK(!admit_process(&sim, 7, false).ok);                   /* already admitted */

    for (int pid = 100; sim.count < MAX_PROCESSES; pid++) CHECK(create_process(&sim, pid).ok);
    CHECK(!create_process(&sim, 5000).ok && sim.count == MAX_PROCESSES);

    /* The CPU becomes idle when RUNNING ends in any of the three ways. */
    int ways[3] = {0, 1, 2};
    for (int i = 0; i < 3; i++) {
        Simulator s; sim_init(&s);
        create_process(&s, 1); admit_process(&s, 1, false); dispatch_process(&s, 1);
        CHECK(s.cpu_pid == 1);
        if (ways[i] == 0) request_io(&s, 1);
        if (ways[i] == 1) suspend_process(&s, 1);
        if (ways[i] == 2) terminate_process(&s, 1);
        CHECK(s.cpu_pid == IDLE_CPU);
    }
    /* Activation does not mean immediate execution. */
    Simulator s; sim_init(&s);
    create_process(&s, 1); admit_process(&s, 1, true); activate_process(&s, 1);
    CHECK(state_is(&s, 1, READY_ACTIVE) && s.cpu_pid == IDLE_CPU);
}

int main(void) {
    test_transition_table();
    test_t1_normal_path();
    test_t2_io_path();
    test_t3_suspend_activate();
    test_t4_suspended_blocked();
    test_t5_cpu_rule();
    test_t6_invalid_operation();
    test_every_operation_in_every_state();
    test_extra_rules();

    printf("%d checks, %d failed\n", checks, failures);
    if (failures == 0) printf("ALL UNIT TESTS PASSED\n");
    return failures == 0 ? 0 : 1;
}
