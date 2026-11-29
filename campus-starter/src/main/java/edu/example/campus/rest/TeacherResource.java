package edu.example.campus.rest;

import edu.example.campus.dto.Inputs;
import edu.example.campus.dto.Views;
import edu.example.campus.model.Course;
import edu.example.campus.model.Registration;
import edu.example.campus.rules.InputProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.AnnouncementService;
import edu.example.campus.service.CourseService;
import edu.example.campus.service.RegistrationService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;

/**
 * Teacher: sees only the classes assigned to this teacher, their rosters, gives marks and
 * posts class announcements. Ownership is checked in the service layer on every call.
 */
@Path("/teacher")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("TEACHER")
@RequestScoped
public class TeacherResource {
    @Inject private CourseService courses;
    @Inject private RegistrationService registrations;
    @Inject private AnnouncementService announcements;

    @GET @Path("/courses")
    public List<Views.CourseRow> myCourses(@Context SecurityContext sc) {
        return courses.forTeacher(sc.getUserPrincipal().getName()).stream()
            .map(c -> Views.CourseRow.from(c, courses.enrolled(c.getId()))).toList();
    }

    @GET @Path("/courses/{id}/roster")
    public List<Views.EnrollmentRow> roster(@PathParam("id") String rawId, @Context SecurityContext sc) {
        Course course = courses.requireOwned(InputRules.positiveId(rawId), sc.getUserPrincipal().getName());
        return registrations.forCourse(course.getId()).stream().map(Views.EnrollmentRow::from).toList();
    }

    @PUT @Path("/registrations/{id}/grade")
    public Views.EnrollmentRow grade(@PathParam("id") String rawId, Inputs.Grade input, @Context SecurityContext sc) {
        if (input == null) throw new InputProblem("JSON body is required");
        Registration r = registrations.grade(InputRules.positiveId(rawId), input.grade(), sc.getUserPrincipal().getName());
        return Views.EnrollmentRow.from(r);
    }

    @GET @Path("/announcements")
    public List<Views.AnnouncementRow> announcements(@Context SecurityContext sc) {
        List<Course> own = courses.forTeacher(sc.getUserPrincipal().getName());
        return announcements.forTeacher(own).stream().map(Views.AnnouncementRow::from).toList();
    }

    @POST @Path("/courses/{id}/announcements")
    public Response announce(@PathParam("id") String rawId, Inputs.Message input, @Context SecurityContext sc) {
        if (input == null) throw new InputProblem("JSON body is required");
        String me = sc.getUserPrincipal().getName();
        Course course = courses.requireOwned(InputRules.positiveId(rawId), me);
        var created = announcements.publishForCourse(course, me, input.title(), input.message());
        return Response.status(Response.Status.CREATED).entity(Views.AnnouncementRow.from(created)).build();
    }

    @DELETE @Path("/announcements/{id}")
    public Response deleteAnnouncement(@PathParam("id") String rawId, @Context SecurityContext sc) {
        announcements.delete(InputRules.positiveId(rawId), sc.getUserPrincipal().getName(), false);
        return Response.noContent().build();
    }
}
