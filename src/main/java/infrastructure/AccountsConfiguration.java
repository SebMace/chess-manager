package infrastructure;

import accounts.createaccount.CreateAccount;
import accounts.domain.AccountId;
import accounts.persistence.JdbcAccounts;
import accounts.security.DelegatingPasswordHasher;
import accounts.security.RandomPasswords;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration
class AccountsConfiguration {
    @Bean
    CreateAccount createAccount(JdbcClient jdbc) {
        return new CreateAccount(new JdbcAccounts(jdbc), new DelegatingPasswordHasher(), new RandomPasswords(),
                AccountId::random);
    }
}
