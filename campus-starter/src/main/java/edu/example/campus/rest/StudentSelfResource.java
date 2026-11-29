package edu.example.campus.rest;

import edu.example.campus.dto.Views;
import edu.example.campus.model.Student;
import edu.example.campus.service.AnnouncementService;
import edu.example.campus.service.RegistrationService;
import edu.example.campus.service.StudentService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.SecurityContext;
import java.util.List;

/** Student: read-only view of one's own profile, classes, marks and announcements. */
@Path("/student")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("STUDENT")
@RequestScoped
public class StudentSelfResource {
    @Inject private StudentService students;
    @Inject private RegistrationService registrations;
    @Inject private AnnouncementService announcements;

    @GET @Path("/profile")
    public Views.StudentRow profile(@Context SecurityContext sc) { return Views.StudentRow.from(me(sc)); }

    @GET @Path("/courses")
    public List<Views.EnrollmentRow> courses(@Context SecurityContext sc) {
        return registrations.forStudent(me(sc).getId()).stream().map(Views.EnrollmentRow::from).toList();
    }

    @GET @Path("/announcements")
    public List<Views.AnnouncementRow> announcements(@Context SecurityContext sc) {
        return announcements.forStudent(me(sc).getId()).stream().map(Views.AnnouncementRow::from).toList();
    }

    /** The student record is found from the signed-in account, never from an id sent by the browser. */
    private Student me(SecurityContext sc) {
        Student student = students.findByUsername(sc.getUserPrincipal().getName());
        if (student == null) throw ApiProblem.notFound("NO_STUDENT_RECORD", "no student record is linked to this account");
        return student;
    }
}
