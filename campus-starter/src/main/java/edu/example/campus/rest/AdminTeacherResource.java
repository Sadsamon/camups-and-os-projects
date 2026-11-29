package edu.example.campus.rest;

import edu.example.campus.dto.Inputs;
import edu.example.campus.dto.Views;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.TeacherService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

/** Headmaster: approve or reject teacher sign-ups, create, disable and delete teachers. */
@Path("/admin/teachers")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("HEADMASTER")
@RequestScoped
public class AdminTeacherResource {
    @Inject private TeacherService service;

    @GET
    public List<Views.TeacherRow> list(@QueryParam("status") String status) {
        return service.list(status).stream().map(Views.TeacherRow::from).toList();
    }

    @POST
    public Response create(Inputs.TeacherSignup input) {
        if (input == null) throw new InputProblem("JSON body is required");
        var teacher = service.createActive(input.fullName(), input.email(), input.username(),
            input.password(), input.department());
        return Response.status(Response.Status.CREATED).entity(Views.TeacherRow.from(teacher)).build();
    }

    /** status ACTIVE = approve or re-enable, REJECTED = reject a sign-up, DISABLED = switch off. */
    @POST @Path("/{id}/status")
    public Views.TeacherRow status(@PathParam("id") String rawId, Inputs.Status input) {
        if (input == null) throw new InputProblem("JSON body is required");
        return Views.TeacherRow.from(service.setStatus(InputRules.positiveId(rawId), input.status()));
    }

    @POST @Path("/{id}/reset-password")
    public Response resetPassword(@PathParam("id") String rawId, Inputs.PasswordReset input) {
        if (input == null) throw new InputProblem("JSON body is required");
        service.resetPassword(InputRules.positiveId(rawId), input.newPassword());
        return Response.noContent().build();
    }

    @DELETE @Path("/{id}")
    public Response delete(@PathParam("id") String rawId) {
        service.delete(InputRules.positiveId(rawId));
        return Response.noContent().build();
    }
}
