package infrastructure;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The command of the back-end, as typed on the server or on the computer of a developer. */
@ExtendWith(OutputCaptureExtension.class)
@Testcontainers
class CreateAccountFromCommandLineTests {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @Test
    void creates_the_account_and_shows_its_password_once(CapturedOutput output) {
        int status = command("alice");

        assertEquals(0, status, output.getAll());
        Matcher shown = Pattern.compile("Password of alice: (\\S+)").matcher(output.getOut());
        assertTrue(shown.find(), output.getAll());
        String password = shown.group(1);
        assertEquals(1, output.getAll().split(Pattern.quote(password), -1).length - 1, "shown once, never logged");
        String hash = jdbc().sql("SELECT password_hash FROM account WHERE username = 'alice'")
                .query(String.class)
                .single();
        assertTrue(PasswordEncoderFactories.createDelegatingPasswordEncoder().matches(password, hash));
    }

    @Test
    void runs_beside_the_back_end_that_is_serving() throws IOException {
        try (ServerSocket taken = new ServerSocket(0)) {
            assertEquals(0, command("gaelle", "--server.address=0.0.0.0", "--server.port=" + taken.getLocalPort()));
        }
    }

    @Test
    void leaves_the_data_of_development_as_it_is() {
        assertEquals(0, command("sacha", "--spring.profiles.active=dev"));

        assertEquals(0, jdbc().sql("SELECT count(*) FROM club").query(Integer.class).single());
    }

    @Test
    void renews_the_password_of_an_account_and_shows_it_once(CapturedOutput output) {
        command("renee");
        String first = passwordShown(output.getOut());
        int before = output.getOut().length();

        int status = ChessManagerApplication.renewPassword("renee", System.out, System.err,
                arguments("--renew-password=renee"));

        assertEquals(0, status, output.getAll());
        String renewed = passwordShown(output.getOut().substring(before));
        String hash = jdbc().sql("SELECT password_hash FROM account WHERE username = 'renee'")
                .query(String.class)
                .single();
        assertTrue(PasswordEncoderFactories.createDelegatingPasswordEncoder().matches(renewed, hash));
        assertFalse(PasswordEncoderFactories.createDelegatingPasswordEncoder().matches(first, hash));
    }

    private static String passwordShown(String output) {
        Matcher shown = Pattern.compile("Password of renee: (\\S+)").matcher(output);
        assertTrue(shown.find(), output);
        return shown.group(1);
    }

    private static int command(String username, String... more) {
        return ChessManagerApplication.createAccount(username, System.out, System.err,
                arguments("--create-account=" + username, more));
    }

    private static String[] arguments(String command, String... more) {
        String[] arguments = new String[more.length + 4];
        arguments[0] = command;
        arguments[1] = "--spring.datasource.url=" + postgres.getJdbcUrl();
        arguments[2] = "--spring.datasource.username=" + postgres.getUsername();
        arguments[3] = "--spring.datasource.password=" + postgres.getPassword();
        System.arraycopy(more, 0, arguments, 4, more.length);
        return arguments;
    }

    private static JdbcClient jdbc() {
        return JdbcClient.create(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
    }
}
