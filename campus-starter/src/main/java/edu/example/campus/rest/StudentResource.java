package edu.example.campus.rest;

import edu.example.campus.dto.PageDto;
import edu.example.campus.dto.StudentDto;
import edu.example.campus.model.Student;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.StudentService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.List;

@Path("/students")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class StudentResource {
    @Inject private StudentService service;

    @GET
    public PageDto<StudentDto> list(@QueryParam("major") String major,
            @QueryParam("page") String page, @QueryParam("size") String size) {
        StudentService.StudentPage data = service.search(major, page, size);
        List<StudentDto> items = data.items().stream().map(StudentDto::from).toList();
        return new PageDto<>(items, data.total(), data.page(), data.size());
    }
    @GET @Path("/{id}")
    public StudentDto one(@PathParam("id") String rawId) {
        long id = InputRules.positiveId(rawId);
        Student student = service.find(id);
        if (student == null) throw ApiProblem.notFound("STUDENT_NOT_FOUND", "student does not exist");
        return StudentDto.from(student);
    }
}
