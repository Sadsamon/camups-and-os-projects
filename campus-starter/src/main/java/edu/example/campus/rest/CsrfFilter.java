package edu.example.campus.rest;

import edu.example.campus.dto.ErrorDto;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.io.IOException;
import java.util.Set;

/**
 * Protection against cross-site request forgery for the API. Every request that changes data
 * must carry the header "X-Requested-With: campus". Our own pages add it; a page on another
 * website cannot add a custom header without permission, so forged requests are refused.
 * (The session cookie is also SameSite=Lax.)
 */
@Provider
public class CsrfFilter implements ContainerRequestFilter {
    private static final Set<String> SAFE = Set.of("GET", "HEAD", "OPTIONS");

    @Override
    public void filter(ContainerRequestContext request) throws IOException {
        if (SAFE.contains(request.getMethod())) return;
        if ("campus".equals(request.getHeaderString("X-Requested-With"))) return;
        request.abortWith(Response.status(403).type(MediaType.APPLICATION_JSON)
            .entity(new ErrorDto("CSRF_HEADER_MISSING", "missing X-Requested-With header")).build());
    }
}
