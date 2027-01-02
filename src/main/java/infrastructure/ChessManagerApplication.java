package infrastructure;

import accounts.createaccount.CreateAccount;
import accounts.createaccount.cli.CreateAccountCommand;
import org.springframework.boot.Banner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.PrintStream;
import java.util.Map;
import java.util.Optional;

@SpringBootApplication
public class ChessManagerApplication {
    public static void main(String[] args) {
        Optional<String> username = CreateAccountCommand.usernameAskedBy(args);
        if (username.isPresent()) {
            System.exit(createAccount(username.get(), System.out, System.err, args));
        }
        SpringApplication.run(ChessManagerApplication.class, args);
    }

    /**
     * Runs the command without a web server, so that it can run beside the back-end that is serving, and quietly,
     * so that the password stands out.
     */
    static int createAccount(String username, PrintStream out, PrintStream err, String... args) {
        SpringApplication application = new SpringApplication(ChessManagerApplication.class);
        application.setWebApplicationType(WebApplicationType.NONE);
        application.setBannerMode(Banner.Mode.OFF);
        application.setDefaultProperties(Map.of("logging.level.root", "warn",
                "chess-manager.demonstration-data", "false"));
        try (ConfigurableApplicationContext context = application.run(args)) {
            return new CreateAccountCommand(context.getBean(CreateAccount.class), out, err).create(username);
        }
    }
}
