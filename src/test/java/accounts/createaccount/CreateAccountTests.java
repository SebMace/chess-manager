package accounts.createaccount;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.InvalidUsername;
import accounts.domain.Username;
import accounts.ports.InMemoryAccounts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateAccountTests {
    private static final AccountId ID = new AccountId(new UUID(0, 1));

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final CreateAccount createAccount =
            new CreateAccount(accounts, password -> "hashed " + password, () -> "drawn", () -> ID);

    @Test
    void the_account_keeps_only_the_hash_of_the_drawn_password() {
        String password = createAccount.create(new Username("xavier"));

        assertEquals("drawn", password);
        assertEquals(new Account(ID, new Username("xavier"), "hashed drawn"),
                accounts.withUsername(new Username("xavier")).orElseThrow());
    }

    @Test
    void a_username_belongs_to_one_account_only() {
        createAccount.create(new Username("xavier"));

        UsernameAlreadyTaken refusal =
                assertThrows(UsernameAlreadyTaken.class, () -> createAccount.create(new Username("Xavier")));
        assertEquals(new Username("xavier"), refusal.username());
    }

    @Test
    void every_account_has_an_identity_of_its_own() {
        assertNotEquals(AccountId.random(), AccountId.random());
    }

    @Test
    void a_username_is_read_without_regard_to_its_capitals() {
        assertEquals("xavier", new Username("Xavier").value());
    }

    @Test
    void a_username_is_read_the_same_way_whatever_the_language_of_the_computer() {
        Locale language = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("tr"));
        try {
            assertEquals("iris", new Username("IRIS").value());
        } finally {
            Locale.setDefault(language);
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "xa vier", "x@vier", "gaëlle"})
    void a_username_is_made_of_unaccented_letters_digits_dots_underscores_and_hyphens(String username) {
        assertThrows(InvalidUsername.class, () -> new Username(username));
    }
}
