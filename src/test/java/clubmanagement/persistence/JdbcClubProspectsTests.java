package clubmanagement.persistence;

import clubmanagement.domain.club.Club;
import clubmanagement.domain.club.ClubRelationship;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.CommitteeCode;
import clubmanagement.domain.club.vo.FfeClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.club.vo.Season;
import clubmanagement.domain.commune.CommuneCode;
import clubmanagement.domain.member.vo.FfeId;
import clubmanagement.domain.member.vo.FfeLicenseType;
import clubmanagement.domain.person.Person;
import clubmanagement.domain.person.vo.PersonId;
import clubmanagement.ports.ClubProspect;
import clubmanagement.ports.ClubProspects;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import javax.sql.DataSource;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers
class JdbcClubProspectsTests {
    @Container
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static final PostalAddress OFFICE = new PostalAddress("12 rue des Échecs", "45000", "Orléans");
    private static final PostalAddress VENUE = new PostalAddress("5 rue du Roi", "45100", "Orléans");
    private static DataSource dataSource;
    private static int created;

    @BeforeAll
    static void migrateSchema() {
        dataSource = new DriverManagerDataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).load().migrate();
    }

    @Test
    void should_list_no_prospect_for_a_club_that_has_none() {
        assertEquals(List.of(), clubProspects().ofClub(aClub()));
    }

    @Test
    void should_list_the_prospects_of_a_club_with_their_email_if_any() {
        ClubId club = aClub();
        registerProspect("Alex", "Durand", null, club);
        registerProspect("Camille", "Martin", "camille@example.org", club);

        List<ClubProspect> prospects = clubProspects().ofClub(club);

        assertEquals(List.of(new ClubProspect("Alex", "Durand", Optional.empty()),
                new ClubProspect("Camille", "Martin", Optional.of("camille@example.org"))), prospects);
    }

    @Test
    void should_not_list_the_prospects_of_another_club() {
        ClubId orleans = aClub();
        registerProspect("Alex", "Durand", null, aClub());

        assertEquals(List.of(), clubProspects().ofClub(orleans));
    }

    @Test
    void should_not_list_the_members_of_the_club() {
        ClubId club = aClub();
        Person maxime = Person.licensedPlayer(nextPerson(), "Maxime", "Roux", new FfeId("K70001"));
        save(maxime, ClubRelationship.membershipOf(maxime, club, FfeLicenseType.A, new Season(2026, 2027)));

        assertEquals(List.of(), clubProspects().ofClub(club));
    }

    @Test
    void should_list_the_prospects_by_last_name_then_first_name() {
        ClubId club = aClub();
        registerProspect("Léa", "Martin", null, club);
        registerProspect("Camille", "Martin", null, club);
        registerProspect("Alex", "Durand", null, club);

        assertEquals(List.of("Alex", "Camille", "Léa"),
                clubProspects().ofClub(club).stream().map(ClubProspect::firstName).toList());
    }

    private ClubProspects clubProspects() { return new JdbcClubProspects(JdbcClient.create(dataSource)); }

    /** Prospects refer to their club, so the club is saved first, with its own FFE identifier. */
    private ClubId aClub() {
        ClubId club = new ClubId(new UUID(0, ++created));
        new JdbcClubRepository(JdbcClient.create(dataSource)).save(new Club(club, "U.S. Orléans.Echecs", true,
                new CommitteeCode("45"), new FfeClubId("G45%03d".formatted(created)),
                new CommuneCode("45234"), OFFICE, VENUE));
        return club;
    }

    private void registerProspect(String firstName, String lastName, String email, ClubId club) {
        Person person = new Person(nextPerson(), firstName, lastName, email);
        save(person, new ClubRelationship(person.id(), club));
    }

    private static PersonId nextPerson() { return new PersonId(new UUID(0, ++created)); }

    private static void save(Person person, ClubRelationship relationship) {
        new JdbcPersonRepository(JdbcClient.create(dataSource)).save(person);
        new JdbcClubRelationshipRepository(JdbcClient.create(dataSource)).save(relationship);
    }
}
