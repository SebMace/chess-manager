package infrastructure;

import accounts.createaccount.CreateAccount;
import accounts.domain.Username;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import support.ApiClient;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** Nothing of the application is reached without signing in (ADR 0047). */
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT)
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SignInTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @LocalServerPort
    private int port;
    @Autowired
    private CreateAccount createAccount;

    @Test
    void after_five_wrong_passwords_even_the_right_one_is_refused_for_a_while() {
        String password = createAccount.create(new Username("camille"));
        ApiClient intruder = new ApiClient(port);
        for (int attempt = 0; attempt < 5; attempt++) {
            assertEquals(401, intruder.signIn("camille", "wrong").statusCode());
        }

        assertEquals(429, intruder.signIn("camille", password).statusCode());
        assertEquals(401, intruder.get("/api/session").statusCode());
    }

    @Test
    void clubs_and_competitions_are_open_unless_the_installation_closes_them() {
        assertEquals("{\"clubsAndCompetitions\":true}", new ApiClient(port).get("/api/features").body());
    }

    private String password;

    @BeforeAll
    void createTheAccountOfAlice() {
        password = createAccount.create(new Username("alice"));
    }

    @Test
    void nothing_is_reached_without_signing_in() {
        ApiClient visitor = new ApiClient(port);

        assertEquals(401, visitor.get("/api/games").statusCode());
        assertEquals(401, visitor.get("/api/clubs?committee=45").statusCode());
        assertEquals(401, visitor.get("/api/session").statusCode());
        assertEquals(401, visitor.post("/api/games/replay", "{\"pgn\":\"1. e4 *\"}").statusCode());
    }

    @Test
    void a_person_signs_in_with_the_password_of_their_account() {
        ApiClient alice = new ApiClient(port);

        assertEquals(204, alice.signIn("Alice", password).statusCode());

        assertEquals("{\"username\":\"alice\"}", alice.get("/api/session").body());
        assertEquals(200, alice.get("/api/games").statusCode());
        assertEquals(200, alice.post("/api/games/replay", "{\"pgn\":\"1. e4 *\"}").statusCode());
    }

    @Test
    void a_wrong_password_and_an_unknown_username_are_refused_alike() {
        HttpResponse<String> wrong = new ApiClient(port).signIn("alice", "wrong");
        HttpResponse<String> unknown = new ApiClient(port).signIn("nobody", password);
        HttpResponse<String> impossible = new ApiClient(port).signIn("no body", password);

        assertEquals(401, wrong.statusCode());
        assertEquals(401, unknown.statusCode());
        assertEquals(401, impossible.statusCode());
        assertEquals(wrong.body(), unknown.body());
        assertEquals(wrong.body(), impossible.body());
    }

    @Test
    void a_person_who_signs_out_reaches_nothing_any_more() {
        ApiClient alice = new ApiClient(port);
        alice.signIn("alice", password);

        assertEquals(204, alice.signOut().statusCode());

        assertEquals(401, alice.get("/api/games").statusCode());
    }

    @Test
    void another_site_cannot_act_in_the_name_of_the_person_signed_in() {
        ApiClient alice = new ApiClient(port);
        alice.signIn("alice", password);

        assertEquals(403, alice.postWithoutToken("/api/games/replay", "{\"pgn\":\"1. e4 *\"}").statusCode());
        assertEquals(403, new ApiClient(port).postWithoutToken("/api/login", "").statusCode());
    }

    @Test
    void the_session_is_new_at_sign_in_and_its_cookie_stays_out_of_reach_of_scripts_and_other_sites() {
        ApiClient alice = new ApiClient(port);
        HttpResponse<String> first = alice.signIn("alice", password);
        String before = alice.cookie("JSESSIONID").orElseThrow();

        HttpResponse<String> second = alice.signIn("alice", password);

        assertNotEquals(before, alice.cookie("JSESSIONID").orElseThrow());
        String cookie = first.headers().allValues("set-cookie").stream()
                .filter(value -> value.startsWith("JSESSIONID="))
                .findFirst()
                .orElseThrow();
        assertTrue(cookie.contains("HttpOnly"), cookie);
        assertTrue(cookie.contains("SameSite=Lax"), cookie);
        assertEquals(204, second.statusCode());
    }
}
