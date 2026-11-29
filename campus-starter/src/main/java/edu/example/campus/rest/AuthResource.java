package edu.example.campus.rest;

import edu.example.campus.dto.Inputs;
import edu.example.campus.dto.Views;
import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.AppUser;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.security.PasswordHasher;
import edu.example.campus.security.RateLimiter;
import edu.example.campus.service.TeacherService;
import edu.example.campus.service.UserService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.AuthenticationStatus;
import jakarta.security.enterprise.SecurityContext;
import jakarta.security.enterprise.authentication.mechanism.http.AuthenticationParameters;
import jakarta.security.enterprise.credential.Password;
import jakarta.security.enterprise.credential.UsernamePasswordCredential;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Locale;
import java.util.Map;

/** Public endpoints: sign in, sign out and teacher sign-up. Everything else needs a session. */
@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequestScoped
public class AuthResource {
    private static final int MAX_FAILURES = 5;
    private static final long FAILURE_WINDOW = 5 * 60 * 1000L;
    private static final int MAX_SIGNUPS = 5;
    private static final long SIGNUP_WINDOW = 60 * 60 * 1000L;

    @Inject private UserService users;
    @Inject private TeacherService teachers;
    @Inject private RateLimiter limiter;
    @Inject private SecurityContext securityContext;

    @POST @Path("/login")
    public Response login(Inputs.Login input, @Context HttpServletRequest request, @Context HttpServletResponse response) {
        if (input == null || input.username() == null || input.username().isBlank()
                || input.password() == null || input.password().isEmpty())
            throw new InputProblem("username and password are required");
        String username = input.username().trim().toLowerCase(Locale.ROOT);
        String key = "login|" + username + "|" + request.getRemoteAddr();
        limiter.assertAllowed(key, MAX_FAILURES, FAILURE_WINDOW);

        AppUser user = users.find(username);
        if (user == null) PasswordHasher.spendTime(input.password());
        if (user == null || !PasswordHasher.verify(input.password(), user.getPasswordHash())) {
            limiter.record(key);
            throw ApiProblem.unauthorized("BAD_CREDENTIALS", "Wrong username or password.");
        }
        // The password is right, so it is safe to explain why the account cannot sign in yet.
        if (user.getStatus() == AccountStatus.PENDING)
            throw ApiProblem.forbidden("PENDING_APPROVAL", "Your teacher account is waiting for the headmaster to approve it.");
        if (user.getStatus() == AccountStatus.REJECTED)
            throw ApiProblem.forbidden("REJECTED", "The headmaster did not approve this sign-up.");
        if (user.getStatus() == AccountStatus.DISABLED)
            throw ApiProblem.forbidden("DISABLED", "This account has been switched off. Please contact the headmaster.");

        if (request.getSession(false) != null) request.changeSessionId();   // new session id after login
        AuthenticationStatus status = securityContext.authenticate(request, response,
            AuthenticationParameters.withParams()
                .credential(new UsernamePasswordCredential(user.getUsername(), new Password(input.password()))));
        if (status != AuthenticationStatus.SUCCESS)
            throw ApiProblem.unauthorized("BAD_CREDENTIALS", "Wrong username or password.");
        limiter.clear(key);
        return Response.ok(new Views.Me(user.getUsername(), user.getFullName(), user.getRole().name())).build();
    }

    @POST @Path("/logout")
    public Response logout(@Context HttpServletRequest request) throws Exception {
        request.logout();
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        return Response.noContent().build();
    }

    @POST @Path("/register-teacher")
    public Response registerTeacher(Inputs.TeacherSignup input, @Context HttpServletRequest request) {
        if (input == null) throw new InputProblem("JSON body is required");
        String key = "signup|" + request.getRemoteAddr();
        limiter.assertAllowed(key, MAX_SIGNUPS, SIGNUP_WINDOW);
        teachers.signUp(input.fullName(), input.email(), input.username(), input.password(), input.department());
        limiter.record(key);
        return Response.status(Response.Status.CREATED).entity(Map.of("status", "PENDING",
            "message", "Sign-up received. You can sign in after the headmaster approves your account.")).build();
    }
}
