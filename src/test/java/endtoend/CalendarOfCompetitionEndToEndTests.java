package endtoend;

import clubmanagement.createclub.CreateClub;
import clubmanagement.domain.club.vo.CommitteeCode;
import clubmanagement.domain.club.vo.FfeClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.commune.CommuneCode;
import competition.createcompetition.CreateCompetition;
import competition.domain.ClubId;
import competition.domain.CompetitionId;
import competition.domain.League;
import competition.domain.Team;
import competition.engageteam.EngageTeam;
import competition.schedulematch.ScheduleMatch;
import infrastructure.ChessManagerApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** HTTP request → CalendarOfCompetition → JDBC → PostgreSQL, with the names of the clubs read in Club Management. */
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT)
@Testcontainers
class CalendarOfCompetitionEndToEndTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static final PostalAddress ADDRESS = new PostalAddress("12 rue des Échecs", "45000", "Orléans");
    private final int port;
    private final CreateClub createClub;
    private final CreateCompetition createCompetition;
    private final EngageTeam engageTeam;
    private final ScheduleMatch scheduleMatch;

    CalendarOfCompetitionEndToEndTests(@LocalServerPort int port, @Autowired CreateClub createClub,
                                       @Autowired CreateCompetition createCompetition,
                                       @Autowired EngageTeam engageTeam, @Autowired ScheduleMatch scheduleMatch) {
        this.port = port;
        this.createClub = createClub;
        this.createCompetition = createCompetition;
        this.engageTeam = engageTeam;
        this.scheduleMatch = scheduleMatch;
    }

    @Test
    void an_administrator_consults_the_calendar_of_a_competition() throws Exception {
        CompetitionId nationale4 = createCompetition.createCompetition("Nationale 4",
                new League("Centre-Val de Loire"), 6);
        Team orleans = engageTeam.engageTeam(nationale4, aClub("Les Cavaliers de la Loire", "DEMO01"));
        Team pithiviers = engageTeam.engageTeam(nationale4, aClub("Pithiviers Roque Club", "DEMO05"));
        scheduleMatch.scheduleMatch(nationale4, 1, LocalDate.of(2026, 10, 11), orleans, pithiviers);

        HttpResponse<String> response = get("/api/competitions/" + nationale4.competitionId() + "/calendar");

        assertEquals(200, response.statusCode());
        assertEquals("""
                {"rounds":[{"number":1,"played":false,"matches":[\
                {"date":"2026-10-11","home":{"clubName":"Les Cavaliers de la Loire","number":1},\
                "away":{"clubName":"Pithiviers Roque Club","number":1}}]}]}""", response.body());
    }

    /** A club of Club Management, known to Competition by its identifier only. */
    private ClubId aClub(String name, String ffeClubId) {
        clubmanagement.domain.club.vo.ClubId club = createClub.execute(name, new CommitteeCode("45"),
                new FfeClubId(ffeClubId), new CommuneCode("45234"), ADDRESS, ADDRESS);
        return new ClubId(club.clubId());
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }
}
