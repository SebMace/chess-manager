package accounts.renewpassword;

import accounts.domain.Account;
import accounts.domain.Username;
import accounts.ports.Accounts;
import accounts.ports.PasswordGenerator;
import accounts.ports.PasswordHasher;

/** The administrator gives a new password to a person who has an account, drawn for that person. */
public class RenewPassword {
    private final Accounts accounts;
    private final PasswordHasher hasher;
    private final PasswordGenerator passwords;

    public RenewPassword(Accounts accounts, PasswordHasher hasher, PasswordGenerator passwords) {
        this.accounts = accounts;
        this.hasher = hasher;
        this.passwords = passwords;
    }

    /** The password returned is the only copy there will ever be: only its hash is kept. */
    public String renew(Username username) {
        Account account = accounts.withUsername(username).orElseThrow(() -> new UnknownAccount(username));
        String password = passwords.draw();
        accounts.replacePassword(account.withPasswordHash(hasher.hash(password)));
        return password;
    }
}
