package edu.example.campus.web;

import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.AppUser;
import edu.example.campus.service.UserService;
import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.security.Principal;

/**
 * Applies to every request.
 *  1. Adds browser security headers (no framing, no inline scripts, no sniffing).
 *  2. Stops the browser from caching pages and data that belong to a signed-in person.
 *  3. Re-checks that a signed-in account is still ACTIVE, so when the headmaster disables
 *     an account its open sessions stop working on the very next request.
 */
@WebFilter("/*")
public class SecurityFilter implements Filter {
    private static final String CSP = "default-src 'self'; script-src 'self'; style-src 'self'; "
        + "img-src 'self' data:; connect-src 'self' ws: wss:; frame-ancestors 'none'; "
        + "base-uri 'self'; form-action 'self'";

    @Inject
    private UserService users;

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        String path = request.getRequestURI().substring(request.getContextPath().length());

        response.setHeader("Content-Security-Policy", CSP);
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "same-origin");
        boolean sensitive = path.startsWith("/api/") || path.startsWith("/headmaster/") || path.startsWith("/teacher/")
            || path.startsWith("/student/") || path.startsWith("/pages/");
        if (sensitive) response.setHeader("Cache-Control", "no-store");

        Principal principal = request.getUserPrincipal();
        if (principal != null && !path.startsWith("/assets/") && !path.equals("/api/auth/logout")) {
            AppUser user = users.find(principal.getName());
            if (user == null || user.getStatus() != AccountStatus.ACTIVE) {
                try { request.logout(); } catch (ServletException ignored) { /* session is invalidated below */ }
                HttpSession session = request.getSession(false);
                if (session != null) session.invalidate();
                if (path.startsWith("/api/")) response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                else response.sendRedirect(request.getContextPath() + "/login.html");
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
