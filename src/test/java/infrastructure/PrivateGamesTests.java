package infrastructure;

import accounts.createaccount.CreateAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import support.ApiClient;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** The application asked directly, by two people, without its screens. */
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT)
@Testcontainers
class PrivateGamesTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static final String GAME = "{\"moves\":[\"e4\"],\"white\":\"Alice\",\"black\":\"Hugo\",\"result\":\"DRAW\"}";

    @LocalServerPort
    private int port;

    private ApiClient alice;
    private ApiClient bruno;

    @BeforeEach
    void signIn(@Autowired CreateAccount createAccount) {
        alice = ApiClient.signedIn(port, createAccount);
        bruno = ApiClient.signedIn(port, createAccount);
    }

    @Test
    void the_game_of_another_person_does_not_exist_for_them() {
        HttpResponse<String> kept = alice.post("/api/games", GAME);
        assertEquals(201, kept.statusCode());
        Matcher id = Pattern.compile("\"id\":\"([^\"]+)\"").matcher(kept.body());
        assertTrue(id.find(), kept.body());
        String game = "/api/games/" + id.group(1);
        assertEquals(200, send(alice, "PUT", game + "/variations/1", "{\"moves\":[\"d4\"]}"));
        String asLeft = alice.get("/api/games").body();

        assertEquals("[]", bruno.get("/api/games").body());
        for (String read : new String[]{"/variations", "/judgements", "/evaluations", "/comments"}) {
            assertEquals(404, bruno.get(game + read).statusCode(), read);
        }
        assertEquals(404, send(bruno, "PUT", game, GAME));
        assertEquals(404, send(bruno, "PUT", game + "/variations/1", "{\"moves\":[\"d4\"]}"));
        for (String move : new String[]{"/moves/1", "/variations/1/moves/1"}) {
            assertEquals(404, send(bruno, "PUT", game + move + "/judgement", "{\"judgement\":\"BAD\"}"), move);
            assertEquals(404, send(bruno, "DELETE", game + move + "/judgement", ""), move);
            assertEquals(404, send(bruno, "PUT", game + move + "/comment", "{\"comment\":\"Non.\"}"), move);
            assertEquals(404, send(bruno, "DELETE", game + move + "/comment", ""), move);
        }
        assertEquals(404, send(bruno, "PUT", game + "/moves/1/evaluation", "{\"evaluation\":\"EQUAL\"}"));
        assertEquals(404, send(bruno, "DELETE", game + "/moves/1/evaluation", ""));
        assertEquals(204, send(bruno, "DELETE", game, ""), "as for a game that no longer exists");

        assertEquals(asLeft, alice.get("/api/games").body());
    }

    private int send(ApiClient person, String method, String path, String json) {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json))
                .build();
        return person.send(request, HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
