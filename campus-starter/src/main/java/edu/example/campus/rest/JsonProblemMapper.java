package edu.example.campus.rest;

import edu.example.campus.dto.ErrorDto;
import jakarta.json.bind.JsonbException;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/** A body that is not valid JSON is the caller's mistake (400), not a server fault. */
@Provider
public class JsonProblemMapper implements ExceptionMapper<JsonbException> {
    @Override
    public Response toResponse(JsonbException ex) {
        return Response.status(400).type(MediaType.APPLICATION_JSON)
            .entity(new ErrorDto("INVALID_JSON", "request body is not valid JSON for this operation")).build();
    }
}
