/*
 * main.c - command-line menu for the process state simulator.
 *
 * All rules live in process.c. This file only reads input, calls an
 * operation and prints the Result. When standard input is not a terminal
 * (for example a test script), the typed text is echoed so a transcript
 * reads like a real session.
 *
 * Usage:  ./simulator            show the full menu every time
 *         ./simulator --no-menu  show only prompts and results (compact)
 */
#include "process.h"

#include <errno.h>
#include <limits.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

typedef enum { INPUT_OK, INPUT_INVALID, INPUT_EOF } InputStatus;

static bool echo_input = false;

/* Reads one line (without the newline). Returns false at end of input. */
static bool read_line(const char *prompt, char *buffer, size_t size) {
    printf("%s", prompt);
    fflush(stdout);
    if (fgets(buffer, (int)size, stdin) == NULL) {
        printf("\n");
        return false;
    }
    size_t length = strlen(buffer);
    if (length > 0 && buffer[length - 1] == '\n') {
        buffer[length - 1] = '\0';
    } else {
        int c;                          /* line was too long: discard the rest */
        while ((c = getchar()) != '\n' && c != EOF) { }
    }
    if (echo_input) printf("%s\n", buffer);
    return true;
}

static InputStatus read_int(const char *prompt, int *out) {
    char line[64];
    if (!read_line(prompt, line, sizeof line)) return INPUT_EOF;

    char *end = NULL;
    errno = 0;
    long value = strtol(line, &end, 10);
    if (end == line || errno != 0 || value > INT_MAX || value < INT_MIN) return INPUT_INVALID;
    while (*end == ' ' || *end == '\t') end++;
    if (*end != '\0') return INPUT_INVALID;
    *out = (int)value;
    return INPUT_OK;
}

static void print_menu(const Simulator *sim) {
    printf("\n=== Process State Simulator ===\n");
    if (sim->cpu_pid == IDLE_CPU) printf("CPU: idle\n");
    else                          printf("CPU: process %d is RUNNING\n", sim->cpu_pid);
    printf(" 1. Create process\n"
           " 2. Admit process\n"
           " 3. Dispatch process\n"
           " 4. Request I/O\n"
           " 5. Complete I/O event\n"
           " 6. Suspend process\n"
           " 7. Activate process\n"
           " 8. Terminate process\n"
           " 9. List processes\n"
           "10. Show transition history\n"
           " 0. Exit\n");
}

static void print_result(const Result *r) {
    printf("%s\n", r->message);
}

static void list_processes(const Simulator *sim) {
    printf("--- Process table (%d of %d used) ---\n", sim->count, MAX_PROCESSES);
    if (sim->count == 0) {
        printf("(no processes yet)\n");
    } else {
        printf("%5s  %s\n", "PID", "STATE");
        for (int i = 0; i < sim->count; i++)
            printf("%5d  %s\n", sim->table[i].pid, state_name(sim->table[i].state));
    }
    if (sim->cpu_pid == IDLE_CPU) printf("CPU: idle\n");
    else                          printf("CPU: process %d is RUNNING\n", sim->cpu_pid);
}

static void show_history(const Simulator *sim) {
    printf("--- Transition history (%d accepted, %d rejected) ---\n",
           sim->history_count, sim->rejected_count);
    if (sim->history_count == 0) printf("(nothing yet)\n");
    for (int i = 0; i < sim->history_count; i++) {
        const HistoryEntry *h = &sim->history[i];
        printf("%3d. process %d: %s -> %s  (%s)\n", i + 1, h->pid,
               state_name(h->from), state_name(h->to), h->operation);
    }
}

/* Asks for a PID. Returns INPUT_OK only when a whole number was typed. */
static InputStatus ask_pid(int *pid) {
    InputStatus status = read_int("PID: ", pid);
    if (status == INPUT_INVALID) printf("Invalid PID. Please type a whole number.\n");
    return status;
}

static void do_admit(Simulator *sim, int pid) {
    Process *p = find_process(sim, pid);
    if (p == NULL || p->state != NEW) {            /* let the rules explain why */
        Result r = admit_process(sim, pid, false);
        print_result(&r);
        return;
    }
    char answer[16];
    if (!read_line("Admit as (A)ctive ready or (S)uspended ready? [A/S]: ", answer, sizeof answer)) return;
    char c = answer[0];
    if (c == 'a' || c == 'A') {
        Result r = admit_process(sim, pid, false);
        print_result(&r);
    } else if (c == 's' || c == 'S') {
        Result r = admit_process(sim, pid, true);
        print_result(&r);
    } else {
        printf("Invalid answer. Type A or S. Nothing was changed.\n");
    }
}

int main(int argc, char **argv) {
    bool show_menu = true;
    for (int i = 1; i < argc; i++) {
        if (strcmp(argv[i], "--no-menu") == 0) {
            show_menu = false;
        } else {
            fprintf(stderr, "Usage: %s [--no-menu]\n", argv[0]);
            return 2;
        }
    }
    echo_input = !isatty(STDIN_FILENO);

    Simulator sim;
    sim_init(&sim);
    printf("Process State Simulator (7 states, max %d processes)\n", MAX_PROCESSES);

    for (;;) {
        if (show_menu) print_menu(&sim);
        int choice;
        InputStatus status = read_int("Choice: ", &choice);
        if (status == INPUT_EOF) break;
        if (status == INPUT_INVALID) {
            printf("Invalid choice. Type a number from the menu.\n");
            continue;
        }
        if (choice == 0) break;
        if (choice == 9)  { list_processes(&sim); continue; }
        if (choice == 10) { show_history(&sim);   continue; }
        if (choice < 1 || choice > 8) {
            printf("Invalid choice. Type a number from the menu.\n");
            continue;
        }

        int pid;
        status = ask_pid(&pid);
        if (status == INPUT_EOF) break;
        if (status == INPUT_INVALID) continue;

        Result r;
        switch (choice) {
        case 1: r = create_process(&sim, pid);    break;
        case 2: do_admit(&sim, pid); continue;
        case 3: r = dispatch_process(&sim, pid);  break;
        case 4: r = request_io(&sim, pid);        break;
        case 5: r = complete_event(&sim, pid);    break;
        case 6: r = suspend_process(&sim, pid);   break;
        case 7: r = activate_process(&sim, pid);  break;
        default: r = terminate_process(&sim, pid); break;
        }
        print_result(&r);
    }
    printf("Goodbye.\n");
    return 0;
}
