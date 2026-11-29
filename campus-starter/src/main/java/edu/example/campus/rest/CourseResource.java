package edu.example.campus.rest;

import edu.example.campus.dto.CourseDto;
import edu.example.campus.dto.PageDto;
import edu.example.campus.model.Course;
import edu.example.campus.rules.InputRules;
import edu.example.campus.service.CourseService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

@Path("/courses")
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class CourseResource {
    @Inject private CourseService service;
    @GET
    public PageDto<CourseDto> list(@QueryParam("keyword") String keyword,
            @QueryParam("page") String page, @QueryParam("size") String size) {
        CourseService.CoursePage data = service.search(keyword,page,size);
        return new PageDto<>(data.items().stream().map(CourseDto::from).toList(),
                data.total(),data.page(),data.size());
    }
    @GET @Path("/{id}")
    public CourseDto one(@PathParam("id") String rawId) {
        Course course = service.find(InputRules.positiveId(rawId));
        if (course == null) throw ApiProblem.notFound("COURSE_NOT_FOUND","course does not exist");
        return CourseDto.from(course);
    }
}
