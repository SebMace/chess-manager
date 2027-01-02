package accounts.domain;

public class InvalidUsername extends RuntimeException {
    public InvalidUsername() {
        super("A username is made of unaccented letters, digits, '.', '_' or '-'");
    }
}
