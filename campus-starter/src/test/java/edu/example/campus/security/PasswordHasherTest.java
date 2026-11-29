package edu.example.campus.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {
    @Test void correctPasswordVerifies() { assertTrue(PasswordHasher.verify("Secret123", PasswordHasher.hash("Secret123"))); }
    @Test void wrongPasswordFails() { assertFalse(PasswordHasher.verify("secret123", PasswordHasher.hash("Secret123"))); }
    @Test void saltMakesHashesDifferent() { assertNotEquals(PasswordHasher.hash("Secret123"), PasswordHasher.hash("Secret123")); }
    @Test void garbageHashFails() { assertFalse(PasswordHasher.verify("x", "garbage")); }
    @Test void randomPasswordMeetsRule() {
        String p = PasswordHasher.randomPassword(14);
        assertEquals(14, p.length());
        assertTrue(p.matches(".*[0-9].*") && p.matches(".*[A-Za-z].*"));
    }
}
