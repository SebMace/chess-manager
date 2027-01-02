package accounts.createaccount.cli;

import accounts.createaccount.CreateAccount;
import accounts.domain.AccountId;
import accounts.ports.InMemoryAccounts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreateAccountCommandTests {
    private final ByteArrayOutputStream shown = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errors = new ByteArrayOutputStream();
    private final CreateAccountCommand command = new CreateAccountCommand(
            new CreateAccount(new InMemoryAccounts(), password -> "hashed", () -> "drawn", AccountId::random),
            new PrintStream(shown), new PrintStream(errors));

    @Test
    void shows_the_password_of_the_new_account() {
        int status = command.create("Xavier");

        assertEquals(0, status);
        assertEquals("Password of xavier: drawn\nIt is not stored anywhere: copy it now.\n", text(shown));
        assertEquals("", text(errors));
    }

    @Test
    void says_that_a_username_is_already_taken_and_shows_no_password() {
        command.create("xavier");
        shown.reset();

        int status = command.create("xavier");

        assertEquals(1, status);
        assertEquals("", text(shown));
        assertEquals("The username xavier is already taken\n", text(errors));
    }

    @Test
    void says_what_a_username_is_made_of() {
        int status = command.create("xa vier");

        assertEquals(1, status);
        assertEquals("", text(shown));
        assertEquals("A username is made of unaccented letters, digits, '.', '_' or '-'\n", text(errors));
    }

    @Test
    void is_asked_for_by_its_option() {
        assertEquals(Optional.of("xavier"), CreateAccountCommand.usernameAskedBy("--create-account=xavier"));
        assertEquals(Optional.of(""), CreateAccountCommand.usernameAskedBy("--create-account"));
        assertEquals(Optional.empty(), CreateAccountCommand.usernameAskedBy("--server.port=8081"));
        assertEquals(Optional.empty(), CreateAccountCommand.usernameAskedBy("--create-accounts=xavier"));
    }

    private static String text(ByteArrayOutputStream stream) {
        return stream.toString().replace(System.lineSeparator(), "\n");
    }
}
