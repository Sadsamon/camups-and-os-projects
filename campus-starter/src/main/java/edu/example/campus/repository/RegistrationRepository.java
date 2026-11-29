package edu.example.campus.repository;

import edu.example.campus.model.Registration;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@RequestScoped
public class RegistrationRepository {
    @PersistenceContext(unitName = "campusPU") private EntityManager em;

    public boolean exists(long studentId, long courseId, String semester) {
        return em.createQuery("SELECT COUNT(r) FROM Registration r WHERE " +
                "r.student.id=:student AND r.course.id=:course AND r.semester=:semester", Long.class)
            .setParameter("student", studentId).setParameter("course", courseId)
            .setParameter("semester", semester).getSingleResult() > 0;
    }
    public long countByStudent(long studentId) {
        return em.createQuery("SELECT COUNT(r) FROM Registration r WHERE r.student.id=:id", Long.class)
            .setParameter("id", studentId).getSingleResult();
    }
    public List<Registration> listByStudent(long studentId) {
        // Fetch relationships explicitly before converting to DTOs.
        return em.createQuery("SELECT r FROM Registration r JOIN FETCH r.student " +
                "JOIN FETCH r.course WHERE r.student.id=:id ORDER BY r.id", Registration.class)
            .setParameter("id", studentId).getResultList();
    }
    public Registration find(long id) { return em.find(Registration.class, id); }
    public long countByCourse(long courseId) {
        return em.createQuery("SELECT COUNT(r) FROM Registration r WHERE r.course.id=:id", Long.class)
            .setParameter("id", courseId).getSingleResult();
    }
    public long countAll() {
        return em.createQuery("SELECT COUNT(r) FROM Registration r", Long.class).getSingleResult();
    }
    public List<Registration> listByCourse(long courseId) {
        return em.createQuery("SELECT r FROM Registration r JOIN FETCH r.student JOIN FETCH r.course " +
                "WHERE r.course.id=:id ORDER BY r.student.name, r.id", Registration.class)
            .setParameter("id", courseId).getResultList();
    }
    public List<Registration> listAll() {
        return em.createQuery("SELECT r FROM Registration r JOIN FETCH r.student JOIN FETCH r.course " +
                "ORDER BY r.course.code, r.student.name, r.id", Registration.class).getResultList();
    }
    public void deleteByStudent(long studentId) {
        em.createQuery("DELETE FROM Registration r WHERE r.student.id=:id").setParameter("id", studentId).executeUpdate();
    }
    public void delete(Registration registration) { em.remove(registration); }
    public void save(Registration registration) { em.persist(registration); }
    public void flush() { em.flush(); }
}
