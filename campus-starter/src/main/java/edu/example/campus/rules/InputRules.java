package edu.example.campus.rules;

import java.util.Locale;

/** Plain Java checks; deliberately testable without Jakarta EE or a database. */
public final class InputRules {
    private InputRules() { }

    public static String required(String raw, String field, int max) {
        if (raw == null || raw.isBlank()) throw new InputProblem(field + " is required");
        String value = raw.trim();
        if (value.length() > max) throw new InputProblem(field + " exceeds " + max + " characters");
        return value;
    }
    public static String major(String raw) {
        return required(raw, "major", 40).toUpperCase(Locale.ROOT);
    }
    public static String email(String raw) {
        String e = required(raw, "email", 120).toLowerCase(Locale.ROOT);
        // Beginner-friendly format rule; Jakarta Validation @Email is also declared on DTOs.
        if (!e.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw new InputProblem("email format is invalid");
        return e;
    }
    public static String courseCode(String raw) {
        String code = required(raw, "course code", 20).toUpperCase(Locale.ROOT);
        if (!code.matches("[A-Z0-9-]+")) throw new InputProblem("course code uses letters, digits or -");
        return code;
    }
    public static String semester(String raw) {
        String s = required(raw, "semester", 24);
        if (!s.matches("[0-9]{4}-(SPRING|FALL)"))
            throw new InputProblem("semester must look like 2026-FALL");
        return s;
    }
    public static long positiveId(String raw) {
        try {
            long id = Long.parseLong(raw);
            if (id <= 0) throw new NumberFormatException();
            return id;
        } catch (NumberFormatException | NullPointerException ex) {
            throw new InputProblem("id must be a positive integer");
        }
    }
    public static int page(String raw) { return positiveInt(raw, 1, 1, 1000000, "page"); }
    public static int size(String raw) { return positiveInt(raw, 5, 1, 20, "size"); }
    private static int positiveInt(String raw, int fallback, int low, int high, String field) {
        if (raw == null) return fallback;
        try {
            int val = Integer.parseInt(raw.trim());
            if (val < low || val > high) throw new InputProblem(field + " must be from " + low + " to " + high);
            return val;
        } catch (NumberFormatException ex) {
            throw new InputProblem(field + " must be an integer");
        }
    }
    public static int offset(int page, int size) {
        long offset = ((long) page - 1L) * size;
        if (offset > Integer.MAX_VALUE) throw new InputProblem("offset is too large");
        return (int) offset;
    }
    public static String keyword(String raw) {
        if (raw == null) return "";
        String value = raw.trim().toUpperCase(Locale.ROOT);
        if (value.length() > 40) throw new InputProblem("keyword is too long");
        if (!value.matches("[A-Z0-9 -]*")) throw new InputProblem("keyword uses letters, digits, space or -");
        return value;
    }

    /** Login name: 3 to 30 characters, lower-case letters, digits, dot, dash, underscore. */
    public static String username(String raw) {
        String u = required(raw, "username", 30).toLowerCase(Locale.ROOT);
        if (u.length() < 3) throw new InputProblem("username needs at least 3 characters");
        if (!u.matches("[a-z0-9._-]+")) throw new InputProblem("username uses letters, digits, dot, dash or underscore");
        return u;
    }
    /** Password: 8 to 64 characters with at least one letter and one digit. Not trimmed. */
    public static String password(String raw) {
        if (raw == null || raw.isEmpty()) throw new InputProblem("password is required");
        if (raw.length() < 8) throw new InputProblem("password needs at least 8 characters");
        if (raw.length() > 64) throw new InputProblem("password is longer than 64 characters");
        if (!raw.matches(".*[A-Za-z].*") || !raw.matches(".*[0-9].*"))
            throw new InputProblem("password needs at least one letter and one digit");
        return raw;
    }
    /** Mark from 0 to 100, or null to clear the mark. */
    public static Integer grade(Integer raw) {
        if (raw == null) return null;
        if (raw < 0 || raw > 100) throw new InputProblem("grade must be from 0 to 100");
        return raw;
    }
    public static String department(String raw) { return required(raw, "department", 60); }
}
