package edu.example.campus.service;

import edu.example.campus.model.AccountStatus;
import edu.example.campus.model.AppUser;
import edu.example.campus.model.Role;
import edu.example.campus.repository.UserRepository;
import edu.example.campus.rest.ApiProblem;
import edu.example.campus.rules.InputRules;
import edu.example.campus.security.PasswordHasher;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

/** Creating accounts and changing passwords. Hashing happens here, never in the browser. */
@RequestScoped
public class UserService {
    @Inject private UserRepository users;

    @Transactional
    public AppUser create(String rawUsername, String rawPassword, String fullName, Role role, AccountStatus status) {
        String username = InputRules.username(rawUsername);
        String password = InputRules.password(rawPassword);
        if (users.findByUsername(username) != null)
            throw ApiProblem.conflict("USERNAME_EXISTS", "that username is already taken");
        AppUser user = new AppUser(username, PasswordHasher.hash(password), role, status, fullName);
        users.save(user);
        users.flush();
        return user;
    }

    public AppUser find(String username) { return users.findByUsername(username); }

    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        AppUser user = users.findByUsername(username);
        if (user == null) throw ApiProblem.notFound("USER_NOT_FOUND", "account does not exist");
        if (!PasswordHasher.verify(currentPassword, user.getPasswordHash()))
            throw ApiProblem.badRequest("WRONG_PASSWORD", "the current password is not correct");
        user.changePasswordHash(PasswordHasher.hash(InputRules.password(newPassword)));
    }

    /** Used by the headmaster; the managed entity is changed inside the caller's transaction. */
    public void resetPassword(AppUser user, String newPassword) {
        user.changePasswordHash(PasswordHasher.hash(InputRules.password(newPassword)));
    }
}
