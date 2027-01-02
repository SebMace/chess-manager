package accounts.security;

import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RandomPasswordsTests {
    private final RandomPasswords passwords = new RandomPasswords();

    @Test
    void a_password_is_long_and_made_of_characters_that_can_be_copied_anywhere() {
        String password = passwords.draw();

        assertTrue(password.matches("[A-Za-z0-9_-]{24}"), password);
    }

    @Test
    void two_passwords_are_never_the_same() {
        assertEquals(100, Stream.generate(passwords::draw).limit(100).collect(Collectors.toSet()).size());
    }
}
