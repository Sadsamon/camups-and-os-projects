package edu.example.campus.rest;

import edu.example.campus.dto.ErrorDto;
import edu.example.campus.rules.InputProblem;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Provider
public class InputProblemMapper implements ExceptionMapper<InputProblem> {
    @Override
    public Response toResponse(InputProblem ex) {
        return Response.status(400).type(MediaType.APPLICATION_JSON)
            .entity(new ErrorDto("INVALID_INPUT", ex.getMessage())).build();
    }
}
