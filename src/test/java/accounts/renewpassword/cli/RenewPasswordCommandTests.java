package accounts.renewpassword.cli;

import accounts.domain.Account;
import accounts.domain.AccountId;
import accounts.domain.Username;
import accounts.ports.InMemoryAccounts;
import accounts.renewpassword.RenewPassword;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RenewPasswordCommandTests {
    private final ByteArrayOutputStream shown = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errors = new ByteArrayOutputStream();
    private final InMemoryAccounts accounts = new InMemoryAccounts();
    private final RenewPasswordCommand command = new RenewPasswordCommand(
            new RenewPassword(accounts, password -> "hashed", () -> "drawn"),
            new PrintStream(shown), new PrintStream(errors));

    @Test
    void shows_the_new_password_of_the_account() {
        accounts.add(new Account(AccountId.random(), new Username("alice"), "hashed lost"));

        int status = command.renew("Alice");

        assertEquals(0, status);
        assertEquals("Password of alice: drawn\nIt is not stored anywhere: copy it now.\n", text(shown));
        assertEquals("", text(errors));
    }

    @Test
    void says_that_there_is_no_such_account_and_shows_no_password() {
        int status = command.renew("bruno");

        assertEquals(1, status);
        assertEquals("", text(shown));
        assertEquals("There is no account bruno\n", text(errors));
    }

    @Test
    void says_what_a_username_is_made_of() {
        int status = command.renew("xa vier");

        assertEquals(1, status);
        assertEquals("", text(shown));
        assertEquals("A username is made of unaccented letters, digits, '.', '_' or '-'\n", text(errors));
    }

    @Test
    void is_asked_for_by_its_option() {
        assertEquals(Optional.of("alice"), RenewPasswordCommand.usernameAskedBy("--renew-password=alice"));
        assertEquals(Optional.of(""), RenewPasswordCommand.usernameAskedBy("--renew-password"));
        assertEquals(Optional.empty(), RenewPasswordCommand.usernameAskedBy("--create-account=alice"));
        assertEquals(Optional.empty(), RenewPasswordCommand.usernameAskedBy("--renew-passwords=alice"));
    }

    private static String text(ByteArrayOutputStream stream) {
        return stream.toString().replace(System.lineSeparator(), "\n");
    }
}
