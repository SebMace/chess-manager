package accounts.createaccount.cli;

import accounts.createaccount.CreateAccount;
import accounts.createaccount.UsernameAlreadyTaken;
import accounts.domain.InvalidUsername;
import accounts.domain.Username;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Optional;

/** The command of the back-end by which the administrator creates an account: the password is shown once. */
public class CreateAccountCommand {
    private static final String OPTION = "--create-account";

    private final CreateAccount createAccount;
    private final PrintStream out;
    private final PrintStream err;

    public CreateAccountCommand(CreateAccount createAccount, PrintStream out, PrintStream err) {
        this.createAccount = createAccount;
        this.out = out;
        this.err = err;
    }

    /** The username given with the option, empty when the option comes without one. */
    public static Optional<String> usernameAskedBy(String... arguments) {
        return Arrays.stream(arguments)
                .filter(argument -> argument.equals(OPTION) || argument.startsWith(OPTION + "="))
                .map(argument -> argument.substring(Math.min(argument.length(), OPTION.length() + 1)))
                .findFirst();
    }

    /** Returns the exit status of the command. */
    public int create(String asked) {
        try {
            Username username = new Username(asked);
            String password = createAccount.create(username);
            out.println("Password of " + username.value() + ": " + password);
            out.println("It is not stored anywhere: copy it now.");
            return 0;
        } catch (InvalidUsername | UsernameAlreadyTaken refusal) {
            err.println(refusal.getMessage());
            return 1;
        }
    }
}
