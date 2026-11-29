package edu.example.campus.rest;

import edu.example.campus.dto.ErrorDto;
import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** Does not reveal user-submitted values or sensitive bean internals. */
@Provider
public class ValidationMapper implements ExceptionMapper<ConstraintViolationException> {
    @Override
    public Response toResponse(ConstraintViolationException ex) {
        return Response.status(400).type(MediaType.APPLICATION_JSON)
            .entity(new ErrorDto("CONSTRAINT_VIOLATION", "request fields failed validation")).build();
    }
}
