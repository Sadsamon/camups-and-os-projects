package edu.example.campus.rest;

import edu.example.campus.dto.Inputs;
import edu.example.campus.dto.PageDto;
import edu.example.campus.dto.StudentDto;
import edu.example.campus.dto.StudentInput;
import edu.example.campus.dto.Views;
import edu.example.campus.model.Student;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.StudentService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import java.net.URI;

/** Headmaster: create, read, update and delete students and their login accounts. */
@Path("/admin/students")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("HEADMASTER")
@RequestScoped
public class AdminStudentResource {
    @Inject private StudentService service;

    @GET
    public PageDto<Views.StudentRow> list(@QueryParam("q") String text,
            @QueryParam("page") String page, @QueryParam("size") String size) {
        StudentService.StudentPage data = service.adminSearch(text, page, size);
        return new PageDto<>(data.items().stream().map(Views.StudentRow::from).toList(),
            data.total(), data.page(), data.size());
    }

    @POST
    public Response create(@Valid StudentInput input, @Context UriInfo uri) {
        if (input == null) throw new InputProblem("JSON student body is required");
        Student created = service.create(input.getName(), input.getEmail(), input.getMajor(),
            input.getUsername(), input.getPassword());
        URI location = uri.getBaseUriBuilder().path("students").path(created.getId().toString()).build();
        return Response.created(location).entity(Views.StudentRow.from(created)).build();
    }

    @PUT @Path("/{id}")
    public StudentDto update(@PathParam("id") String rawId, @Valid StudentInput input) {
        if (input == null) throw new InputProblem("JSON student body is required");
        return StudentDto.from(service.update(InputRules.positiveId(rawId),
            input.getName(), input.getEmail(), input.getMajor()));
    }

    @DELETE @Path("/{id}")
    public Response delete(@PathParam("id") String rawId) {
        service.delete(InputRules.positiveId(rawId));
        return Response.noContent().build();
    }

    @POST @Path("/{id}/status")
    public Views.StudentRow status(@PathParam("id") String rawId, Inputs.Status input) {
        if (input == null) throw new InputProblem("JSON body is required");
        return Views.StudentRow.from(service.setStatus(InputRules.positiveId(rawId), input.status()));
    }

    @POST @Path("/{id}/reset-password")
    public Response resetPassword(@PathParam("id") String rawId, Inputs.PasswordReset input) {
        if (input == null) throw new InputProblem("JSON body is required");
        service.resetPassword(InputRules.positiveId(rawId), input.newPassword());
        return Response.noContent().build();
    }
}
