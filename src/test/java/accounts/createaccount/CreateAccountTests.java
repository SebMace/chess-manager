package accounts.createaccount;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.InvalidLogin;
import accounts.domain.Login;
import accounts.ports.InMemoryAccounts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateAccountTests {
    private static final AccountId ID = new AccountId(new UUID(0, 1));

    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final CreateAccount createAccount =
            new CreateAccount(accounts, password -> "hashed " + password, () -> "drawn", () -> ID);

    @Test
    void the_account_keeps_only_the_hash_of_the_drawn_password() {
        String password = createAccount.create(new Login("xavier"));

        assertEquals("drawn", password);
        assertEquals(new Account(ID, new Login("xavier"), "hashed drawn"),
                accounts.withLogin(new Login("xavier")).orElseThrow());
    }

    @Test
    void a_login_belongs_to_one_account_only() {
        createAccount.create(new Login("xavier"));

        assertThrows(LoginAlreadyTaken.class, () -> createAccount.create(new Login("Xavier")));
    }

    @Test
    void a_login_is_read_without_regard_to_its_capitals() {
        assertEquals("xavier", new Login("Xavier").value());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "xa vier", "x@vier"})
    void a_login_is_made_of_letters_digits_dots_underscores_and_hyphens(String login) {
        assertThrows(InvalidLogin.class, () -> new Login(login));
    }
}
