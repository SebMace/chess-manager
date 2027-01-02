package accounts.security;

import accounts.ports.PasswordHasher;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Each hash names its algorithm, so that a stronger one can replace it later without losing the accounts. */
public class DelegatingPasswordHasher implements PasswordHasher {
    private final PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    @Override
    public String hash(String password) {
        return encoder.encode(password);
    }
}
