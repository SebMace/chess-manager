package accounts.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DelegatingPasswordHasherTests {
    @Test
    void the_hash_says_how_it_was_made_and_recognizes_the_password_alone() {
        String hash = new DelegatingPasswordHasher().hash("correct horse");

        assertTrue(hash.startsWith("{bcrypt}"), hash);
        assertFalse(hash.contains("correct horse"));
        assertTrue(PasswordEncoderFactories.createDelegatingPasswordEncoder().matches("correct horse", hash));
        assertFalse(PasswordEncoderFactories.createDelegatingPasswordEncoder().matches("wrong horse", hash));
    }
}
