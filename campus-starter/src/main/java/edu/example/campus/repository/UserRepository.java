package edu.example.campus.repository;

import edu.example.campus.model.AppUser;
import edu.example.campus.model.Role;
import jakarta.enterprise.context.RequestScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@RequestScoped
public class UserRepository {
    @PersistenceContext(unitName = "campusPU") private EntityManager em;

    public AppUser findByUsername(String username) {
        return em.createQuery("SELECT u FROM AppUser u WHERE u.username = :name", AppUser.class)
            .setParameter("name", username).getResultStream().findFirst().orElse(null);
    }
    public long countByRole(Role role) {
        return em.createQuery("SELECT COUNT(u) FROM AppUser u WHERE u.role = :role", Long.class)
            .setParameter("role", role).getSingleResult();
    }
    public void save(AppUser user) { em.persist(user); }
    public void delete(AppUser user) { em.remove(user); }
    public void flush() { em.flush(); }
}
