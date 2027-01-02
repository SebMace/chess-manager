package accounts.renewpassword.cli;

import accounts.domain.InvalidUsername;
import accounts.domain.Username;
import accounts.renewpassword.RenewPassword;
import accounts.renewpassword.UnknownAccount;

import java.io.PrintStream;
import java.util.Arrays;
import java.util.Optional;

/** The command of the back-end by which the administrator renews a password: the new one is shown once. */
public class RenewPasswordCommand {
    private static final String OPTION = "--renew-password";

    private final RenewPassword renewPassword;
    private final PrintStream out;
    private final PrintStream err;

    public RenewPasswordCommand(RenewPassword renewPassword, PrintStream out, PrintStream err) {
        this.renewPassword = renewPassword;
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
    public int renew(String asked) {
        try {
            Username username = new Username(asked);
            String password = renewPassword.renew(username);
            out.println("Password of " + username.value() + ": " + password);
            out.println("It is not stored anywhere: copy it now.");
            return 0;
        } catch (InvalidUsername | UnknownAccount refusal) {
            err.println(refusal.getMessage());
            return 1;
        }
    }
}
