package endtoend;

import accounts.createaccount.CreateAccount;
import infrastructure.ChessManagerApplication;
import org.junit.jupiter.api.BeforeEach;
import support.ApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** HTTP request → ReplayGame → chesslib. */
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT)
@Testcontainers
class ReplayGameEndToEndTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private final int port;
    private ApiClient api;

    @BeforeEach
    void signIn(@Autowired CreateAccount createAccount) {
        api = ApiClient.signedIn(port, createAccount);
    }

    ReplayGameEndToEndTests(@LocalServerPort int port) {
        this.port = port;
    }

    @Test
    void a_player_replays_a_game() throws Exception {
        HttpResponse<String> response = replay("1. Nf3 *");

        assertEquals(200, response.statusCode());
        assertEquals("""
                {"startingPosition":"rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",\
                "moves":[{"san":"Nf3","position":"rnbqkbnr/pppppppp/8/8/8/5N2/PPPPPPPP/RNBQKB1R b KQkq - 1 1"}],"result":"UNKNOWN"}""",
                response.body());
    }

    @Test
    void the_player_is_told_which_move_is_illegal() throws Exception {
        HttpResponse<String> response = replay("1. Nf3 Nf6 2. e5 *");

        assertEquals(400, response.statusCode());
        assertEquals("""
                {"illegalMove":"2. e5"}""", response.body());
    }

    @Test
    void a_text_that_tells_no_game_is_refused() throws Exception {
        HttpResponse<String> response = replay("this is not a game");

        assertEquals(400, response.statusCode());
        assertEquals("", response.body());
    }

    private HttpResponse<String> replay(String pgn) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/games/replay"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"pgn\":\"" + pgn + "\"}"))
                .build();
        return api.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
