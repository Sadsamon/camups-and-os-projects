package edu.example.campus.repository;

import edu.example.campus.model.Student;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@RequestScoped
public class StudentRepository {
    @PersistenceContext(unitName = "campusPU")
    private EntityManager em;

    public List<Student> list(String major, int offset, int size) {
        return em.createQuery("SELECT s FROM Student s WHERE " +
                "(:major = '' OR s.major = :major) ORDER BY s.name, s.id", Student.class)
            .setParameter("major", major)
            .setFirstResult(offset).setMaxResults(size).getResultList();
    }
    public long count(String major) {
        return em.createQuery("SELECT COUNT(s) FROM Student s WHERE " +
                "(:major = '' OR s.major = :major)", Long.class)
            .setParameter("major", major).getSingleResult();
    }
    public Student find(long id) { return em.find(Student.class, id); }
    public Student findByEmail(String email) {
        return em.createQuery("SELECT s FROM Student s WHERE s.email=:email", Student.class)
            .setParameter("email", email).getResultStream().findFirst().orElse(null);
    }
    public Student findByUsername(String username) {
        return em.createQuery("SELECT s FROM Student s WHERE s.user.username = :name", Student.class)
            .setParameter("name", username).getResultStream().findFirst().orElse(null);
    }
    public List<Student> search(String text, int offset, int size) {
        return em.createQuery("SELECT s FROM Student s WHERE (:text = '' OR UPPER(s.name) LIKE :pattern " +
                "OR UPPER(s.major) LIKE :pattern OR UPPER(s.email) LIKE :pattern) ORDER BY s.name, s.id", Student.class)
            .setParameter("text", text).setParameter("pattern", "%" + text + "%")
            .setFirstResult(offset).setMaxResults(size).getResultList();
    }
    public long countSearch(String text) {
        return em.createQuery("SELECT COUNT(s) FROM Student s WHERE (:text = '' OR UPPER(s.name) LIKE :pattern " +
                "OR UPPER(s.major) LIKE :pattern OR UPPER(s.email) LIKE :pattern)", Long.class)
            .setParameter("text", text).setParameter("pattern", "%" + text + "%").getSingleResult();
    }
    public long countAll() {
        return em.createQuery("SELECT COUNT(s) FROM Student s", Long.class).getSingleResult();
    }
    public void save(Student student) { em.persist(student); }
    public void delete(Student student) { em.remove(student); }
    public void flush() { em.flush(); }
}
