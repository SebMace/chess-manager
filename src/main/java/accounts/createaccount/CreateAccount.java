package accounts.createaccount;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.Username;
import accounts.ports.Accounts;
import accounts.ports.PasswordGenerator;
import accounts.ports.PasswordHasher;

import java.util.function.Supplier;

/** The administrator creates the account of a person they invite, with a password drawn for that person. */
public class CreateAccount {
    private final Accounts accounts;
    private final PasswordHasher hasher;
    private final PasswordGenerator passwords;
    private final Supplier<AccountId> ids;

    public CreateAccount(Accounts accounts, PasswordHasher hasher, PasswordGenerator passwords,
                         Supplier<AccountId> ids) {
        this.accounts = accounts;
        this.hasher = hasher;
        this.passwords = passwords;
        this.ids = ids;
    }

    /** The password returned is the only copy there will ever be: only its hash is kept. */
    public String create(Username username) {
        if (accounts.withUsername(username).isPresent()) {
            throw new UsernameAlreadyTaken(username);
        }
        String password = passwords.draw();
        accounts.add(new Account(ids.get(), username, hasher.hash(password)));
        return password;
    }
}
