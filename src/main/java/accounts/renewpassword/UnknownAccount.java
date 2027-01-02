package accounts.renewpassword;

import accounts.domain.Username;

public class UnknownAccount extends RuntimeException {
    private final transient Username username;

    public UnknownAccount(Username username) {
        super("There is no account " + username.value());
        this.username = username;
    }

    public Username username() {
        return username;
    }
}
