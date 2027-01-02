package infrastructure;

import accounts.createaccount.CreateAccount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import support.ApiClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** As deployed: clubs and competitions are closed to everyone, signed in or not (ADR 0047). */
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT,
        properties = "chess-manager.clubs-and-competitions=false")
@Testcontainers
class ClosedClubsTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    @LocalServerPort
    private int port;

    @Autowired
    private CreateAccount createAccount;

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/clubs?committee=45",
            "/api/clubs/00000000-0000-0000-0000-000000000001/members",
            "/api/clubs/00000000-0000-0000-0000-000000000001/prospects",
            "/api/clubs/00000000-0000-0000-0000-000000000001/opening-hours",
            "/api/competitions",
            "/api/communes?postcode=45200",
            "/api/postcodes?commune=45208",
            "/api/towns?postcode=45200"})
    void nothing_about_clubs_and_competitions_is_answered(String route) {
        assertEquals(403, ApiClient.signedIn(port, createAccount).get(route).statusCode());
    }

    @Test
    void nothing_about_clubs_can_be_written() {
        assertEquals(403, ApiClient.signedIn(port, createAccount).post("/api/clubs", "{}").statusCode());
    }

    @Test
    void the_games_stay_open() {
        assertEquals(200, ApiClient.signedIn(port, createAccount).get("/api/games").statusCode());
    }

    @Test
    void the_screens_are_told_what_is_open_before_anyone_signs_in() {
        assertEquals("{\"clubsAndCompetitions\":false}", new ApiClient(port).get("/api/features").body());
    }
}
