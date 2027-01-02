package endtoend;

import clubmanagement.ports.ClubRepository;
import clubmanagement.domain.club.Club;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.CommitteeCode;
import clubmanagement.domain.club.vo.FfeClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.commune.CommuneCode;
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
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** Walking skeleton: HTTP request → CreateClub → JDBC → PostgreSQL. */
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT)
@Testcontainers
class CreateClubEndToEndTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private final int port;
    private final ClubRepository clubs;
    private ApiClient api;

    @BeforeEach
    void signIn(@Autowired CreateAccount createAccount) {
        api = ApiClient.signedIn(port, createAccount);
    }

    CreateClubEndToEndTests(@LocalServerPort int port, @Autowired ClubRepository clubs) {
        this.port = port;
        this.clubs = clubs;
    }

    @Test
    void an_administrator_creates_a_club_with_its_information() throws Exception {
        Club club = clubs.find(createClub("""
                {"name": "U.S. Orléans.Echecs", "committeeCode": "45", "ffeClubId": "G45001", "communeCode": "45234", "registeredOffice": {"street": "12 rue des Échecs", "postcode": "45000", "town": "Orléans"},
                 "playingVenue": {"street": "5 rue du Roi", "postcode": "45100", "town": "Orléans"}}"""))
                .orElseThrow();

        assertEquals("U.S. Orléans.Echecs", club.name());
        assertTrue(club.managedByApplication());
        assertEquals(Optional.of(new CommitteeCode("45")), club.committee());
        assertEquals(Optional.of(new FfeClubId("G45001")), club.ffeClubId());
        assertEquals(new CommuneCode("45234"), club.commune());
        assertEquals(new PostalAddress("12 rue des Échecs", "45000", "Orléans"), club.registeredOffice());
        assertEquals(new PostalAddress("5 rue du Roi", "45100", "Orléans"), club.playingVenue());
    }

    @Test
    void a_club_cannot_be_created_without_its_departmental_committee() throws Exception {
        HttpResponse<Void> response = post("{\"name\": \"Montargis\"}");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_without_its_ffe_identifier() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "U.S. Orléans.Echecs", "committeeCode": "45", "communeCode": "45234", "registeredOffice": {"street": "12 rue des Échecs", "postcode": "45000", "town": "Orléans"},
                 "playingVenue": {"street": "5 rue du Roi", "postcode": "45100", "town": "Orléans"}}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_with_a_blank_ffe_identifier() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "U.S. Orléans.Echecs", "committeeCode": "45", "ffeClubId": "   ", "communeCode": "45234", "registeredOffice": {"street": "12 rue des Échecs", "postcode": "45000", "town": "Orléans"},
                 "playingVenue": {"street": "5 rue du Roi", "postcode": "45100", "town": "Orléans"}}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_without_its_commune() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "Échiquier Orléanais", "committeeCode": "45", "ffeClubId": "G45006"}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_in_a_commune_outside_the_department_of_its_committee() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "Olivet – La Tour prend garde", "committeeCode": "45", "ffeClubId": "G45007", "communeCode": "53169", "registeredOffice": {"street": "12 rue des Échecs", "postcode": "45000", "town": "Orléans"},
                 "playingVenue": {"street": "5 rue du Roi", "postcode": "45100", "town": "Orléans"}}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_without_its_registered_office() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "Loury Échecs", "committeeCode": "45", "ffeClubId": "G45008", "communeCode": "45188"}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_with_an_incomplete_registered_office() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "Loury Échecs", "committeeCode": "45", "ffeClubId": "G45009", "communeCode": "45188",
                 "registeredOffice": {"street": "3 place de l'Église", "postcode": "45470", "town": " "}}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_with_a_registered_office_postcode_that_is_not_five_digits() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "Loury Échecs", "committeeCode": "45", "ffeClubId": "G45010", "communeCode": "45188",
                 "registeredOffice": {"street": "3 place de l'Église", "postcode": "4547", "town": "Loury"}}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_club_cannot_be_created_without_its_playing_venue() throws Exception {
        HttpResponse<Void> response = post("""
                {"name": "Loury Échecs", "committeeCode": "45", "ffeClubId": "G45012", "communeCode": "45188",
                 "registeredOffice": {"street": "3 place de l'Église", "postcode": "45470", "town": "Loury"}}""");

        assertEquals(400, response.statusCode());
    }

    @Test
    void a_second_club_cannot_use_the_same_ffe_identifier() throws Exception {
        createClub("""
                {"name": "Echiquier du Gâtinais", "committeeCode": "45", "ffeClubId": "G45100", "communeCode": "45208", "registeredOffice": {"street": "12 rue des Échecs", "postcode": "45000", "town": "Orléans"},
                 "playingVenue": {"street": "5 rue du Roi", "postcode": "45100", "town": "Orléans"}}""");

        HttpResponse<Void> response = post("""
                {"name": "Gâtinais Échecs", "committeeCode": "45", "ffeClubId": "g45100", "communeCode": "45208", "registeredOffice": {"street": "12 rue des Échecs", "postcode": "45000", "town": "Orléans"},
                 "playingVenue": {"street": "5 rue du Roi", "postcode": "45100", "town": "Orléans"}}""");

        assertEquals(409, response.statusCode());
    }

    @Test
    void the_communes_of_the_department_of_its_committee_are_offered_for_a_club() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/communes?committee=45")).GET().build();

        HttpResponse<String> response = api.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("{\"code\":\"45232\",\"name\":\"Olivet\"}"), response.body());
        assertFalse(response.body().contains("53169"));
    }

    @Test
    void the_towns_la_poste_delivers_with_a_postcode_are_offered_for_an_address() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/towns?postcode=45240")).GET().build();

        HttpResponse<String> response = api.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("[\"LA FERTE ST AUBIN\",\"LIGNY LE RIBAULT\",\"MARCILLY EN VILLETTE\",\"MENESTREAU EN VILLETTE\",\"SENNELY\"]",
                response.body());
    }

    @Test
    void no_town_is_offered_for_a_postcode_that_is_not_made_of_five_digits() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/towns?postcode=45A00")).GET().build();

        HttpResponse<Void> response = api.send(request, HttpResponse.BodyHandlers.discarding());

        assertEquals(400, response.statusCode());
    }

    @Test
    void the_postcodes_la_poste_delivers_a_town_with_are_offered_for_an_address() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/postcodes?town=ORLEANS")).GET().build();

        HttpResponse<String> response = api.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("[\"45000\",\"45100\"]", response.body());
    }

    @Test
    void the_town_la_poste_delivers_a_commune_as_is_offered_with_its_postcodes() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/towns?commune=45232")).GET().build();

        HttpResponse<String> response = api.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertEquals("[{\"name\":\"OLIVET\",\"postcodes\":[\"45160\"]}]", response.body());
    }

    @Test
    void an_administrator_consults_the_clubs_of_a_committee() throws Exception {
        ClubId loury = createClub("""
                {"name": "Cercle fictif de Loury", "committeeCode": "45", "ffeClubId": "G45996", "communeCode": "45188", "registeredOffice": {"street": "3 place de l'Église", "postcode": "45470", "town": "Loury"},
                 "playingVenue": {"street": "3 place de l'Église", "postcode": "45470", "town": "Loury"}}""");
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/clubs?committee=45")).GET().build();

        HttpResponse<String> response = api.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("{\"id\":\"" + loury.clubId() + "\",\"name\":\"Cercle fictif de Loury\",\"commune\":\"Loury\",\"ffeClubId\":\"G45996\"}"),
                response.body());
    }

    @Test
    void no_demonstration_club_is_created_outside_the_development_profile() {
        assertFalse(clubs.existsWithFfeClubId(new FfeClubId("DEMO01")));
    }

    private ClubId createClub(String json) throws Exception {
        HttpResponse<Void> response = post(json);

        assertEquals(201, response.statusCode());
        String location = response.headers().firstValue("Location").orElseThrow();
        assertTrue(location.contains("/api/clubs/"), location);
        return new ClubId(UUID.fromString(location.substring(location.lastIndexOf('/') + 1)));
    }

    private HttpResponse<Void> post(String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/clubs"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return api.send(request, HttpResponse.BodyHandlers.discarding());
    }
}
