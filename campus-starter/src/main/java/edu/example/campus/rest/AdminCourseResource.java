package edu.example.campus.rest;

import edu.example.campus.dto.CourseInput;
import edu.example.campus.dto.Views;
import edu.example.campus.model.Course;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.CourseService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.*;
import java.net.URI;
import java.util.List;

/** Headmaster: manage classes (courses) and choose the teacher of each class. */
@Path("/admin/courses")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("HEADMASTER")
@RequestScoped
public class AdminCourseResource {
    @Inject private CourseService service;

    @GET
    public List<Views.CourseRow> list() {
        return service.listAll().stream().map(c -> Views.CourseRow.from(c, service.enrolled(c.getId()))).toList();
    }

    @POST
    public Response create(@Valid CourseInput input, @Context UriInfo uri) {
        if (input == null) throw new InputProblem("JSON course body is required");
        Course created = service.create(input.getCode(), input.getTitle(), input.getTeacherId());
        URI location = uri.getBaseUriBuilder().path("courses").path(created.getId().toString()).build();
        return Response.created(location).entity(Views.CourseRow.from(created, 0)).build();
    }

    @PUT @Path("/{id}")
    public Views.CourseRow update(@PathParam("id") String rawId, @Valid CourseInput input) {
        if (input == null) throw new InputProblem("JSON course body is required");
        long id = InputRules.positiveId(rawId);
        Course course = service.update(id, input.getCode(), input.getTitle(), input.getTeacherId());
        return Views.CourseRow.from(course, service.enrolled(id));
    }

    @DELETE @Path("/{id}")
    public Response delete(@PathParam("id") String rawId) {
        service.delete(InputRules.positiveId(rawId));
        return Response.noContent().build();
    }
}
