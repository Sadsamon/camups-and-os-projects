package edu.example.campus.repository;

import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.Teacher;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@RequestScoped
public class TeacherRepository {
    @PersistenceContext(unitName = "campusPU") private EntityManager em;

    /** status == null returns every teacher. Pending sign-ups come first. */
    public List<Teacher> list(AccountStatus status) {
        return em.createQuery("SELECT t FROM Teacher t WHERE (:status IS NULL OR t.user.status = :status) " +
                "ORDER BY CASE WHEN t.user.status = edu.example.campus.model.AccountStatus.PENDING THEN 0 ELSE 1 END, t.name, t.id",
                Teacher.class).setParameter("status", status).getResultList();
    }
    public long countByStatus(AccountStatus status) {
        return em.createQuery("SELECT COUNT(t) FROM Teacher t WHERE t.user.status = :status", Long.class)
            .setParameter("status", status).getSingleResult();
    }
    public long count() {
        return em.createQuery("SELECT COUNT(t) FROM Teacher t", Long.class).getSingleResult();
    }
    public Teacher find(long id) { return em.find(Teacher.class, id); }
    public Teacher findByEmail(String email) {
        return em.createQuery("SELECT t FROM Teacher t WHERE t.email = :email", Teacher.class)
            .setParameter("email", email).getResultStream().findFirst().orElse(null);
    }
    public Teacher findByUsername(String username) {
        return em.createQuery("SELECT t FROM Teacher t WHERE t.user.username = :name", Teacher.class)
            .setParameter("name", username).getResultStream().findFirst().orElse(null);
    }
    public void save(Teacher teacher) { em.persist(teacher); }
    public void delete(Teacher teacher) { em.remove(teacher); }
    public void flush() { em.flush(); }
}
