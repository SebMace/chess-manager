package accounts.ports;

public interface PasswordHasher {
    String hash(String password);
}
