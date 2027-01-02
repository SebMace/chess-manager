package accounts.ports;

import accounts.domain.Account;
import accounts.domain.Username;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryAccounts implements Accounts {
    private final Map<Username, Account> accounts = new HashMap<>();

    @Override
    public Optional<Account> withUsername(Username username) {
        return Optional.ofNullable(accounts.get(username));
    }

    @Override
    public void add(Account account) {
        accounts.put(account.username(), account);
    }

    @Override
    public void replacePassword(Account account) {
        accounts.put(account.username(), account);
    }
}
