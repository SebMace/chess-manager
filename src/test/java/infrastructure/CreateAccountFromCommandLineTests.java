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
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The command of the back-end, as typed on the server or on the computer of a developer. */
@ExtendWith(OutputCaptureExtension.class)
@Testcontainers
class CreateAccountFromCommandLineTests {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @Test
    void creates_the_account_and_shows_its_password_once(CapturedOutput output) {
        int status = command("xavier");

        assertEquals(0, status, output.getAll());
        Matcher shown = Pattern.compile("Password of xavier: (\\S+)").matcher(output.getOut());
        assertTrue(shown.find(), output.getAll());
        String password = shown.group(1);
        assertEquals(1, output.getAll().split(Pattern.quote(password), -1).length - 1, "shown once, never logged");
        String hash = jdbc().sql("SELECT password_hash FROM account WHERE username = 'xavier'")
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

    private static int command(String username, String... more) {
        String[] arguments = new String[more.length + 4];
        arguments[0] = "--create-account=" + username;
        arguments[1] = "--spring.datasource.url=" + postgres.getJdbcUrl();
        arguments[2] = "--spring.datasource.username=" + postgres.getUsername();
        arguments[3] = "--spring.datasource.password=" + postgres.getPassword();
        System.arraycopy(more, 0, arguments, 4, more.length);
        return ChessManagerApplication.createAccount(username, System.out, System.err, arguments);
    }

    private static JdbcClient jdbc() {
        return JdbcClient.create(new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword()));
    }
}
