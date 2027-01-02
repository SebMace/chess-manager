package accounts.createaccount;

import accounts.domain.Username;

public class UsernameAlreadyTaken extends RuntimeException {
    private final transient Username username;

    public UsernameAlreadyTaken(Username username) {
        super("The username " + username.value() + " is already taken");
        this.username = username;
    }

    public Username username() {
        return username;
    }
}
