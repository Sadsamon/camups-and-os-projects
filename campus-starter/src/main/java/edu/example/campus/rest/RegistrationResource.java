package edu.example.campus.rest;

import edu.example.campus.dto.RegistrationDto;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.RegistrationService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/registrations")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class RegistrationResource {
    @Inject private RegistrationService service;
    @GET
    public List<RegistrationDto> forStudent(@QueryParam("studentId") String rawStudentId) {
        return service.forStudent(InputRules.positiveId(rawStudentId))
            .stream().map(RegistrationDto::from).toList();
    }
}
