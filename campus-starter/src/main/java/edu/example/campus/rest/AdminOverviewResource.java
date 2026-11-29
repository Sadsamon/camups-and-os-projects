package edu.example.campus.rest;

import edu.example.campus.dto.Views;
import edu.example.campus.model.AccountStatus;
import edu.example.campus.repository.CourseRepository;
import edu.example.campus.repository.RegistrationRepository;
import edu.example.campus.repository.StudentRepository;
import edu.example.campus.repository.TeacherRepository;
import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/admin/overview")
@Produces(MediaType.APPLICATION_JSON)
@RolesAllowed("HEADMASTER")
@RequestScoped
public class AdminOverviewResource {
    @Inject private StudentRepository students;
    @Inject private TeacherRepository teachers;
    @Inject private CourseRepository courses;
    @Inject private RegistrationRepository registrations;

    @GET
    public Views.Overview overview() {
        return new Views.Overview(students.countAll(), teachers.count(),
            teachers.countByStatus(AccountStatus.PENDING), courses.countAll(), registrations.countAll());
    }
}
