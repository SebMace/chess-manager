package accounts.persistence;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.Username;
import accounts.ports.Accounts;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Optional;
import java.util.UUID;

public class JdbcAccounts implements Accounts {
    private final JdbcClient jdbc;

    public JdbcAccounts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Account> withUsername(Username username) {
        return jdbc.sql("SELECT id, username, password_hash FROM account WHERE username = :username")
                .param("username", username.value())
                .query((row, index) -> new Account(new AccountId(row.getObject("id", UUID.class)),
                        new Username(row.getString("username")), row.getString("password_hash")))
                .optional();
    }

    @Override
    public void add(Account account) {
        jdbc.sql("INSERT INTO account (id, username, password_hash) VALUES (:id, :username, :passwordHash)")
                .param("id", account.id().value())
                .param("username", account.username().value())
                .param("passwordHash", account.passwordHash())
                .update();
    }

    @Override
    public void replacePassword(Account account) {
        jdbc.sql("UPDATE account SET password_hash = :passwordHash WHERE id = :id")
                .param("id", account.id().value())
                .param("passwordHash", account.passwordHash())
                .update();
    }
}
