package edu.example.campus.service;

import edu.example.campus.model.Announcement;
import edu.example.campus.model.Course;
import edu.example.campus.repository.AnnouncementRepository;
import edu.example.campus.repository.CourseRepository;
import edu.example.campus.repository.RegistrationRepository;
import edu.example.campus.rest.ApiProblem;
import edu.example.campus.rules.InputRules;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import java.util.List;

@RequestScoped
public class AnnouncementService {
    @Inject private AnnouncementRepository announcements;
    @Inject private CourseRepository courses;
    @Inject private RegistrationRepository registrations;

    /** School-wide announcements. */
    public List<Announcement> latest() { return announcements.latest(); }

    /** School-wide plus the announcements of every course the student is enrolled in. */
    public List<Announcement> forStudent(long studentId) {
        List<Long> courseIds = registrations.listByStudent(studentId).stream()
            .map(r -> r.getCourse().getId()).distinct().toList();
        return announcements.forCourses(courseIds);
    }

    /** School-wide plus the announcements of the teacher's own courses. */
    public List<Announcement> forTeacher(List<Course> ownCourses) {
        return announcements.forCourses(ownCourses.stream().map(Course::getId).toList());
    }

    /** Headmaster: school-wide announcement. */
    @Transactional
    public Announcement publish(String rawTitle, String rawMessage) {
        return save(new Announcement(
            InputRules.required(rawTitle, "title", 100),
            InputRules.required(rawMessage, "message", 500)));
    }

    /** Teacher: announcement for one of the teacher's own courses (ownership checked by the caller). */
    @Transactional
    public Announcement publishForCourse(Course course, String author, String rawTitle, String rawMessage) {
        return save(new Announcement(
            InputRules.required(rawTitle, "title", 100),
            InputRules.required(rawMessage, "message", 500), course, author));
    }

    private Announcement save(Announcement announcement) {
        announcements.save(announcement);
        announcements.flush();
        return announcement;
    }

    /** The headmaster may delete any announcement; a teacher only the ones that teacher wrote. */
    @Transactional
    public void delete(long id, String username, boolean headmaster) {
        Announcement announcement = announcements.find(id);
        if (announcement == null) throw ApiProblem.notFound("ANNOUNCEMENT_NOT_FOUND", "announcement does not exist");
        if (!headmaster && !announcement.getAuthor().equals(username))
            throw ApiProblem.forbidden("NOT_YOUR_ANNOUNCEMENT", "you can only delete your own announcements");
        announcements.delete(announcement);
    }
}
