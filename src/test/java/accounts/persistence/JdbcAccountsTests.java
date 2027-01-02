package accounts.persistence;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.Username;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Testcontainers
class JdbcAccountsTests {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static JdbcAccounts accounts;

    @BeforeAll
    static void migrateSchema() {
        DriverManagerDataSource dataSource =
                new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
        accounts = new JdbcAccounts(JdbcClient.create(dataSource));
    }

    @Test
    void gives_back_the_account_of_a_username() {
        Account account = new Account(AccountId.random(), new Username("gaelle"), "{noop}hash");

        accounts.add(account);

        assertEquals(Optional.of(account), accounts.withUsername(new Username("Gaelle")));
        assertEquals(Optional.empty(), accounts.withUsername(new Username("nobody")));
    }

    @Test
    void replaces_the_password_of_one_account_only() {
        Account renewed = new Account(AccountId.random(), new Username("renee"), "{noop}lost");
        Account other = new Account(AccountId.random(), new Username("other"), "{noop}kept");
        accounts.add(renewed);
        accounts.add(other);

        accounts.replacePassword(renewed.withPasswordHash("{noop}new"));

        assertEquals("{noop}new", accounts.withUsername(new Username("renee")).orElseThrow().passwordHash());
        assertEquals(Optional.of(other), accounts.withUsername(new Username("other")));
    }

    @Test
    void the_database_refuses_a_second_account_under_the_same_username() {
        accounts.add(new Account(AccountId.random(), new Username("alice"), "{noop}first"));

        assertThrows(DuplicateKeyException.class,
                () -> accounts.add(new Account(AccountId.random(), new Username("alice"), "{noop}second")));
    }
}
