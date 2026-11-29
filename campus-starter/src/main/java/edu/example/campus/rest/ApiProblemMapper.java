package edu.example.campus.rest;

import edu.example.campus.dto.ErrorDto;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Provider
public class ApiProblemMapper implements ExceptionMapper<ApiProblem> {
    @Override
    public Response toResponse(ApiProblem ex) {
        return Response.status(ex.getStatus()).type(MediaType.APPLICATION_JSON)
            .entity(new ErrorDto(ex.getCode(), ex.getMessage())).build();
    }
}
