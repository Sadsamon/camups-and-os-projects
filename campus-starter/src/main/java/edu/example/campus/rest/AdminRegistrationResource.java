package edu.example.campus.rest;

import edu.example.campus.dto.RegistrationInput;
import edu.example.campus.dto.Views;
import edu.example.campus.model.Registration;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.RegistrationService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/** Headmaster: enroll students in classes and remove enrollments. */
@Path("/admin/registrations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("HEADMASTER")
@RequestScoped
public class AdminRegistrationResource {
    @Inject private RegistrationService service;

    @GET
    public List<Views.EnrollmentRow> list() {
        return service.all().stream().map(Views.EnrollmentRow::from).toList();
    }

    @POST
    public Response enroll(@Valid RegistrationInput input) {
        if (input == null) throw new InputProblem("JSON registration body is required");
        if (input.getStudentId() == null || input.getCourseId() == null)
            throw new InputProblem("studentId and courseId are required");
        Registration created = service.enroll(input.getStudentId(), input.getCourseId(), input.getSemester());
        return Response.status(Response.Status.CREATED).entity(Views.EnrollmentRow.from(created)).build();
    }

    @DELETE @Path("/{id}")
    public Response remove(@PathParam("id") String rawId) {
        service.unenroll(InputRules.positiveId(rawId));
        return Response.noContent().build();
    }
}
