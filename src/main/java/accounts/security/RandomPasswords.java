package accounts.security;

import accounts.ports.PasswordGenerator;

import java.security.SecureRandom;
import java.util.Base64;

public class RandomPasswords implements PasswordGenerator {
    private static final int BYTES = 18;

    private final SecureRandom random = new SecureRandom();

    @Override
    public String draw() {
        byte[] bytes = new byte[BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
