package edu.example.campus.rules;

/** Input validation failure. Distinct from database/server exceptions. */
public final class InputProblem extends RuntimeException {
    public InputProblem(String message) { super(message); }
}
