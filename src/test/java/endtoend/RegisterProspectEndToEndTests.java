package endtoend;

import clubmanagement.domain.club.vo.ClubId;
import accounts.createaccount.CreateAccount;
import infrastructure.ChessManagerApplication;
import org.junit.jupiter.api.BeforeEach;
import support.ApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** HTTP request → RegisterProspect, ProspectsOfClub → JDBC → PostgreSQL. */
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT)
@Testcontainers
class RegisterProspectEndToEndTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private final int port;
    private final JdbcClient jdbc;
    private static int createdClubs;
    private ApiClient api;

    @BeforeEach
    void signIn(@Autowired CreateAccount createAccount) {
        api = ApiClient.signedIn(port, createAccount);
    }

    RegisterProspectEndToEndTests(@LocalServerPort int port, @Autowired JdbcClient jdbc) {
        this.port = port;
        this.jdbc = jdbc;
    }

    @Test
    void an_administrator_registers_a_prospect_of_a_club_with_their_email() throws Exception {
        ClubId club = createClub();

        HttpResponse<String> response = registerProspect(club.clubId(), """
                {"firstName": "Camille", "lastName": "Martin", "email": "camille@example.org"}""");

        assertEquals(201, response.statusCode());
        assertEquals(List.of(Map.of("first_name", "Camille", "last_name", "Martin", "email", "camille@example.org",
                        "status", "PROSPECT")), jdbc.sql("""
                        select p.first_name, p.last_name, p.email, r.status
                        from person p join club_relationship r on r.person_id = p.id
                        where r.club_id = ?""").param(club.clubId()).query().listOfRows());
    }

    @Test
    void a_prospect_without_an_email_can_be_registered() throws Exception {
        assertEquals(201, registerProspect(createClub().clubId(), """
                {"firstName": "Alex", "lastName": "Durand", "email": null}""").statusCode());
    }

    @Test
    void a_prospect_without_a_last_name_is_refused() throws Exception {
        assertEquals(400, registerProspect(createClub().clubId(), """
                {"firstName": "Alex", "lastName": " ", "email": null}""").statusCode());
    }

    @Test
    void a_prospect_of_an_unknown_club_is_refused() throws Exception {
        assertEquals(404, registerProspect(new UUID(0, 99), """
                {"firstName": "Alex", "lastName": "Durand", "email": null}""").statusCode());
    }

    @Test
    void an_administrator_consults_the_prospects_of_a_club() throws Exception {
        ClubId club = createClub();
        registerProspect(club.clubId(), """
                {"firstName": "Camille", "lastName": "Martin", "email": "camille@example.org"}""");
        registerProspect(club.clubId(), """
                {"firstName": "Alex", "lastName": "Durand", "email": null}""");

        HttpResponse<String> response = api.get("/api/clubs/" + club.clubId() + "/prospects");

        assertEquals(200, response.statusCode());
        assertEquals("""
                [{"firstName":"Alex","lastName":"Durand","email":null},\
                {"firstName":"Camille","lastName":"Martin","email":"camille@example.org"}]""", response.body());
    }

    private HttpResponse<String> registerProspect(UUID club, String json) throws Exception {
        return send("POST", "/api/clubs/" + club + "/prospects", json);
    }

    private ClubId createClub() throws Exception {
        createdClubs++;
        HttpResponse<String> response = send("POST", "/api/clubs", """
                {"name": "Cercle fictif %d", "committeeCode": "45", "ffeClubId": "G45%03d", "communeCode": "45234",
                 "registeredOffice": {"street": "12 rue des Échecs", "postcode": "45000", "town": "Orléans"},
                 "playingVenue": {"street": "5 rue du Roi", "postcode": "45100", "town": "Orléans"}}"""
                .formatted(createdClubs, createdClubs));
        assertEquals(201, response.statusCode());
        String location = response.headers().firstValue("Location").orElseThrow();
        return new ClubId(UUID.fromString(location.substring(location.lastIndexOf('/') + 1)));
    }

    private HttpResponse<String> send(String method, String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json))
                .build();
        return api.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
