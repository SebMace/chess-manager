package accounts.ports;

import accounts.domain.Account;
import accounts.domain.Username;

import java.util.Optional;

public interface Accounts {
    Optional<Account> withUsername(Username username);

    void add(Account account);
}
