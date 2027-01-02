package infrastructure;

import accounts.createaccount.CreateAccount;
import accounts.domain.AccountId;
import accounts.persistence.JdbcAccounts;
import accounts.ports.Accounts;
import accounts.renewpassword.RenewPassword;
import accounts.security.DelegatingPasswordHasher;
import accounts.security.RandomPasswords;
import accounts.signin.SignInAttempts;
import accounts.signin.rest.SessionController;
import accounts.signin.security.AccountSignIns;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.Clock;

@Configuration
class AccountsConfiguration {
    @Bean
    Accounts accounts(JdbcClient jdbc) {
        return new JdbcAccounts(jdbc);
    }

    @Bean
    AccountSignIns accountSignIns(Accounts accounts) {
        return new AccountSignIns(accounts);
    }

    @Bean
    SignInAttempts signInAttempts() {
        return new SignInAttempts(Clock.systemUTC());
    }

    @Bean
    SessionController sessionController() {
        return new SessionController();
    }

    @Bean
    CreateAccount createAccount(Accounts accounts) {
        return new CreateAccount(accounts, new DelegatingPasswordHasher(), new RandomPasswords(),
                AccountId::random);
    }

    @Bean
    RenewPassword renewPassword(Accounts accounts) {
        return new RenewPassword(accounts, new DelegatingPasswordHasher(), new RandomPasswords());
    }
}
