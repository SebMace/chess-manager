package infrastructure;

import accounts.createaccount.CreateAccount;
import accounts.createaccount.cli.CreateAccountCommand;
import accounts.renewpassword.RenewPassword;
import accounts.renewpassword.cli.RenewPasswordCommand;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.PrintStream;
import java.util.Map;

@SpringBootApplication
public class ChessManagerApplication {
    public static void main(String[] args) {
        CreateAccountCommand.usernameAskedBy(args)
                .ifPresent(username -> System.exit(createAccount(username, System.out, System.err, args)));
        RenewPasswordCommand.usernameAskedBy(args)
                .ifPresent(username -> System.exit(renewPassword(username, System.out, System.err, args)));
        SpringApplication.run(ChessManagerApplication.class, args);
    }

    static int createAccount(String username, PrintStream out, PrintStream err, String... args) {
        try (ConfigurableApplicationContext context = forACommand(args)) {
            return new CreateAccountCommand(context.getBean(CreateAccount.class), out, err).create(username);
        }
    }

    static int renewPassword(String username, PrintStream out, PrintStream err, String... args) {
        try (ConfigurableApplicationContext context = forACommand(args)) {
            return new RenewPasswordCommand(context.getBean(RenewPassword.class), out, err).renew(username);
        }
    }

    /**
     * Starts without a web server, so that a command can run beside the back-end that is serving, and quietly,
     * so that the password stands out.
     */
    private static ConfigurableApplicationContext forACommand(String[] args) {
        SpringApplication application = new SpringApplication(ChessManagerApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setBannerMode(Banner.Mode.OFF);
        application.setDefaultProperties(Map.of("logging.level.root", "warn",
                "chess-manager.demonstration-data", "false"));
        return application.run(args);
    }
}
