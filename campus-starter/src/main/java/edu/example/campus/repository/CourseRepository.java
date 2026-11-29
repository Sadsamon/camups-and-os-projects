package edu.example.campus.repository;

import edu.example.campus.model.Course;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@RequestScoped
public class CourseRepository {
    @PersistenceContext(unitName = "campusPU") private EntityManager em;

    public List<Course> list(String keyword, int offset, int size) {
        // InputRules.keyword restricts wildcard characters in this introductory query.
        return em.createQuery("SELECT c FROM Course c WHERE " +
                "(:keyword = '' OR UPPER(c.code) LIKE :pattern OR " +
                "UPPER(c.title) LIKE :pattern) ORDER BY c.code, c.id", Course.class)
            .setParameter("keyword", keyword).setParameter("pattern", "%" + keyword + "%")
            .setFirstResult(offset).setMaxResults(size).getResultList();
    }
    public long count(String keyword) {
        return em.createQuery("SELECT COUNT(c) FROM Course c WHERE " +
                "(:keyword = '' OR UPPER(c.code) LIKE :pattern OR " +
                "UPPER(c.title) LIKE :pattern)", Long.class)
            .setParameter("keyword", keyword).setParameter("pattern", "%" + keyword + "%")
            .getSingleResult();
    }
    public Course find(long id) { return em.find(Course.class, id); }
    public Course findByCode(String code) {
        return em.createQuery("SELECT c FROM Course c WHERE c.code = :code", Course.class)
            .setParameter("code", code).getResultStream().findFirst().orElse(null);
    }
    public List<Course> listAll() {
        return em.createQuery("SELECT c FROM Course c ORDER BY c.code, c.id", Course.class).getResultList();
    }
    public List<Course> listByTeacher(long teacherId) {
        return em.createQuery("SELECT c FROM Course c WHERE c.teacher.id = :id ORDER BY c.code", Course.class)
            .setParameter("id", teacherId).getResultList();
    }
    public long countAll() {
        return em.createQuery("SELECT COUNT(c) FROM Course c", Long.class).getSingleResult();
    }
    public void unassignTeacher(long teacherId) {
        em.createQuery("UPDATE Course c SET c.teacher = NULL WHERE c.teacher.id = :id")
            .setParameter("id", teacherId).executeUpdate();
    }
    public void save(Course course) { em.persist(course); }
    public void delete(Course course) { em.remove(course); }
    public void flush() { em.flush(); }
}
