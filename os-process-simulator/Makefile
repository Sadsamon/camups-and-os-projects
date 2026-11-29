# Process State Simulator - build with:  make        run with:  make run
# Works with GCC on Ubuntu 22.04 (WSL2) and on GitHub Actions / Codespaces.

CC      ?= gcc
CFLAGS  ?= -std=c11 -Wall -Wextra -Wpedantic -Werror -O2
BUILD   := build

.PHONY: all run test unit scenarios update-golden clean

all: $(BUILD)/simulator

$(BUILD):
	mkdir -p $(BUILD)

$(BUILD)/simulator: src/main.c src/process.c src/process.h | $(BUILD)
	$(CC) $(CFLAGS) -D_POSIX_C_SOURCE=200809L -o $@ src/main.c src/process.c

$(BUILD)/unit_tests: tests/unit_tests.c src/process.c src/process.h | $(BUILD)
	$(CC) $(CFLAGS) -Isrc -o $@ tests/unit_tests.c src/process.c

run: $(BUILD)/simulator
	./$(BUILD)/simulator

# Unit tests check every state pair; scenario tests replay the six brief tests
# through the real program and compare with the stored expected output.
test: unit scenarios

unit: $(BUILD)/unit_tests
	./$(BUILD)/unit_tests

scenarios: $(BUILD)/simulator
	./tests/run_scenarios.sh

# Only for the authors: regenerate expected output after a deliberate change.
update-golden: $(BUILD)/simulator
	./tests/run_scenarios.sh --update

clean:
	rm -rf $(BUILD)
