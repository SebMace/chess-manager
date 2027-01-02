package accounts.ports;

import accounts.domain.Account;
import accounts.domain.Login;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class InMemoryAccounts implements Accounts {
    private final Map<Login, Account> accounts = new HashMap<>();

    @Override
    public Optional<Account> withLogin(Login login) {
        return Optional.ofNullable(accounts.get(login));
    }

    @Override
    public void add(Account account) {
        accounts.put(account.login(), account);
    }
}
