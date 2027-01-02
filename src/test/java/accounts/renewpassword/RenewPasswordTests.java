package accounts.renewpassword;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.Username;
import accounts.ports.InMemoryAccounts;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RenewPasswordTests {
    private static final AccountId ID = new AccountId(new UUID(0, 1));

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final RenewPassword renewPassword =
            new RenewPassword(accounts, password -> "hashed " + password, () -> "drawn");

    @Test
    void the_account_stays_the_same_and_keeps_only_the_hash_of_the_new_password() {
        accounts.add(new Account(ID, new Username("alice"), "hashed lost"));

        String password = renewPassword.renew(new Username("alice"));

        assertEquals("drawn", password);
        assertEquals(new Account(ID, new Username("alice"), "hashed drawn"),
                accounts.withUsername(new Username("alice")).orElseThrow());
    }

    @Test
    void there_is_no_password_to_renew_without_an_account() {
        UnknownAccount refusal =
                assertThrows(UnknownAccount.class, () -> renewPassword.renew(new Username("bruno")));

        assertEquals(new Username("bruno"), refusal.username());
    }
}
