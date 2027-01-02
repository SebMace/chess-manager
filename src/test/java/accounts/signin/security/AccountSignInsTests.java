package accounts.signin.security;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.Username;
import accounts.ports.InMemoryAccounts;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AccountSignInsTests {
    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final AccountSignIns signIns = new AccountSignIns(accounts);

    @Test
    void the_session_is_known_by_the_identifier_of_the_account_which_never_changes() {
        accounts.add(new Account(new AccountId(new UUID(0, 7)), new Username("alice"), "{noop}secret"));

        UserDetails signedIn = signIns.loadUserByUsername("Alice");

        assertEquals("00000000-0000-0000-0000-000000000007", signedIn.getUsername());
        assertEquals("{noop}secret", signedIn.getPassword());
        assertEquals(new Username("alice"), ((SignedInAccount) signedIn).username());
        assertEquals(0, signedIn.getAuthorities().size());
    }

    @Test
    void the_hash_is_forgotten_once_the_password_is_checked() {
        accounts.add(new Account(AccountId.random(), new Username("alice"), "{noop}secret"));
        UserDetails signedIn = signIns.loadUserByUsername("alice");

        ((CredentialsContainer) signedIn).eraseCredentials();

        assertNull(signedIn.getPassword());
    }

    @Test
    void an_unknown_or_impossible_username_finds_no_account() {
        assertThrows(UsernameNotFoundException.class, () -> signIns.loadUserByUsername("nobody"));
        assertThrows(UsernameNotFoundException.class, () -> signIns.loadUserByUsername("no body"));
    }
}
