package edu.example.campus.security;

import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.AppUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.security.enterprise.credential.Credential;
import jakarta.security.enterprise.credential.UsernamePasswordCredential;
import jakarta.security.enterprise.identitystore.CredentialValidationResult;
import jakarta.security.enterprise.identitystore.IdentityStore;
import java.util.Set;

/**
 * Checks a user name and password against the users table.
 * Only ACTIVE accounts can sign in; the account's role becomes its security role.
 */
@ApplicationScoped
public class CampusIdentityStore implements IdentityStore {
    @PersistenceContext(unitName = "campusPU")
    private EntityManager em;

    @Override
    public CredentialValidationResult validate(Credential credential) {
        if (!(credential instanceof UsernamePasswordCredential login)) {
            return CredentialValidationResult.NOT_VALIDATED_RESULT;
        }
        AppUser user = em.createQuery("SELECT u FROM AppUser u WHERE u.username = :name", AppUser.class)
            .setParameter("name", login.getCaller().toLowerCase())
            .getResultStream().findFirst().orElse(null);
        String typed = login.getPasswordAsString();
        if (user == null) {
            PasswordHasher.spendTime(typed);
            return CredentialValidationResult.INVALID_RESULT;
        }
        if (!PasswordHasher.verify(typed, user.getPasswordHash())
                || user.getStatus() != AccountStatus.ACTIVE) {
            return CredentialValidationResult.INVALID_RESULT;
        }
        return new CredentialValidationResult(user.getUsername(), Set.of(user.getRole().name()));
    }
}
