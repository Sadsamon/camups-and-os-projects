package edu.example.campus.repository;

import edu.example.campus.model.Announcement;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;

@RequestScoped
public class AnnouncementRepository {
    @PersistenceContext(unitName = "campusPU") private EntityManager em;

    /** School-wide announcements only (no course). */
    public List<Announcement> latest() {
        return em.createQuery("SELECT a FROM Announcement a WHERE a.course IS NULL ORDER BY a.id DESC", Announcement.class)
            .setMaxResults(20).getResultList();
    }
    /** School-wide announcements plus announcements of the given courses. */
    public List<Announcement> forCourses(List<Long> courseIds) {
        if (courseIds.isEmpty()) return latest();
        return em.createQuery("SELECT a FROM Announcement a WHERE a.course IS NULL OR a.course.id IN :ids " +
                "ORDER BY a.id DESC", Announcement.class)
            .setParameter("ids", courseIds).setMaxResults(30).getResultList();
    }
    public Announcement find(long id) { return em.find(Announcement.class, id); }
    public void save(Announcement announcement) { em.persist(announcement); }
    public void delete(Announcement announcement) { em.remove(announcement); }
    public void deleteByCourse(long courseId) {
        em.createQuery("DELETE FROM Announcement a WHERE a.course.id=:id").setParameter("id", courseId).executeUpdate();
    }
    public void flush() { em.flush(); }
}
