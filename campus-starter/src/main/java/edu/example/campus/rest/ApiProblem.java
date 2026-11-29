package edu.example.campus.rest;

/** Intentional HTTP error in an application use case; never a catch-all for JPA faults. */
public final class ApiProblem extends RuntimeException {
    private final int status;
    private final String code;

    private ApiProblem(int status, String code, String message) {
        super(message); this.status = status; this.code = code;
    }
    public int getStatus() { return status; }
    public String getCode() { return code; }

    public static ApiProblem badRequest(String code, String message) { return new ApiProblem(400, code, message); }
    public static ApiProblem unauthorized(String code, String message) { return new ApiProblem(401, code, message); }
    public static ApiProblem forbidden(String code, String message) { return new ApiProblem(403, code, message); }
    public static ApiProblem notFound(String code, String message) { return new ApiProblem(404, code, message); }
    public static ApiProblem conflict(String code, String message) { return new ApiProblem(409, code, message); }
    public static ApiProblem tooManyRequests(String code, String message) { return new ApiProblem(429, code, message); }
}
