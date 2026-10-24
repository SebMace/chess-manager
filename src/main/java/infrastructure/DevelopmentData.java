package infrastructure;

import clubmanagement.createclub.CreateClub;
import clubmanagement.domain.club.vo.ClubId;
import clubmanagement.domain.club.vo.CommitteeCode;
import clubmanagement.domain.club.vo.FfeClubId;
import clubmanagement.domain.club.vo.PostalAddress;
import clubmanagement.domain.commune.CommuneCode;
import clubmanagement.domain.member.vo.EloRating;
import clubmanagement.domain.member.vo.FfeId;
import clubmanagement.domain.member.vo.FfeLicenseType;
import clubmanagement.domain.member.vo.FideTitle;
import clubmanagement.membersofclub.MembersOfClub;
import clubmanagement.ports.ClubMember;
import clubmanagement.registermember.RegisterNewMember;
import competition.createcompetition.CreateCompetition;
import competition.domain.CompetitionId;
import competition.domain.GameResult;
import competition.domain.League;
import competition.domain.MatchId;
import competition.domain.Team;
import competition.engageteam.EngageTeam;
import competition.recordmatchresults.PlayedBoard;
import competition.recordmatchresults.RecordMatchResults;
import competition.schedulematch.ScheduleMatch;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Fictitious clubs and players for local development, created through the use cases so that they follow
 * the domain rules. Each start empties the tables first, so that every run begins from the same data. Entirely
 * fictitious: real club names, FFE identifiers and people are FFE or personal data. The identifiers start with
 * DEMO so that they cannot be mistaken for real ones.
 * <p>
 * Eight clubs of ten players each: an interclub competition between them takes seven rounds. They all engage a
 * team in the Nationale 4 of the Centre-Val de Loire league for the current season, whose first round, on
 * 11 October 2026, Orléans played against Pithiviers: its six boards are recorded.
 */
class DevelopmentData implements ApplicationRunner {
    private static final CommitteeCode LOIRET = new CommitteeCode("45");
    private static final int PLAYERS_PER_CLUB = 10;
    private static final long RATING_SEED = 2026;
    private static final int MEAN_RATING = 1800;
    private static final int RATING_SPREAD = 200;
    private static final int LOWEST_RATING = 1300;
    private static final int HIGHEST_RATING = 2400;
    private static final LocalDate FIRST_ROUND_DATE = LocalDate.of(2026, 10, 11);
    private static final int BOARDS = 6;
    /**
     * The result of each board of the first round, from the point of view of White. Orléans receives, so it has
     * White on the odd boards: it loses the board 1 and wins the boards 3 and 4, the three others are draws.
     */
    private static final List<GameResult> FIRST_ROUND_RESULTS = List.of(GameResult.BLACK_WINS, GameResult.DRAW,
            GameResult.WHITE_WINS, GameResult.BLACK_WINS, GameResult.DRAW, GameResult.DRAW);

    private record DemonstrationClub(String name, String ffeClubId, String commune, PostalAddress registeredOffice,
                                     PostalAddress playingVenue) {
        DemonstrationClub(String name, String ffeClubId, String commune, PostalAddress address) {
            this(name, ffeClubId, commune, address, address);
        }
    }

    private static final List<DemonstrationClub> CLUBS = List.of(
            new DemonstrationClub("Les Cavaliers de la Loire", "DEMO01", "45234",
                    new PostalAddress("12 rue des Échecs", "45000", "Orléans")),
            new DemonstrationClub("Échiquier du Val", "DEMO02", "45298",
                    new PostalAddress("3 allée des Pions", "45750", "Saint-Pryvé-Saint-Mesmin"),
                    new PostalAddress("8 rue des Tours", "45160", "Olivet")),
            new DemonstrationClub("Tour de Loury", "DEMO03", "45188",
                    new PostalAddress("3 place de l'Église", "45470", "Loury")),
            new DemonstrationClub("Cercle des Quatre Tours", "DEMO04", "45208",
                    new PostalAddress("2 rue des Fous", "45200", "Montargis")),
            new DemonstrationClub("Pithiviers Roque Club", "DEMO05", "45252",
                    new PostalAddress("4 place du Pion", "45300", "Pithiviers")),
            new DemonstrationClub("Les Fous de la Loire", "DEMO06", "45155",
                    new PostalAddress("6 quai des Cavaliers", "45500", "Gien")),
            new DemonstrationClub("Dame Blanche de Braye", "DEMO07", "45284",
                    new PostalAddress("9 rue de la Dame", "45800", "Saint-Jean-de-Braye")),
            new DemonstrationClub("Beaugency Échiquier Royal", "DEMO08", "45028",
                    new PostalAddress("1 rue du Roi", "45190", "Beaugency")));

    private static final List<String> FIRST_NAMES = List.of("Alice", "Antoine", "Bastien", "Chloé", "Damien",
            "Élodie", "Fabien", "Gaëlle", "Hugo", "Inès", "Julien", "Karine", "Louis", "Margaux", "Nicolas", "Océane",
            "Paul", "Quentin", "Romane", "Sébastien");
    private static final List<String> LAST_NAMES = List.of("Bernard", "Dubois", "Thomas", "Robert", "Richard", "Petit",
            "Durand", "Leroy", "Moreau", "Simon", "Laurent", "Lefebvre", "Michel", "Garcia", "David", "Bertrand", "Roux",
            "Vincent", "Fournier", "Morel");

    private final JdbcClient jdbc;
    private final CreateClub createClub;
    private final RegisterNewMember registerNewMember;
    private final CreateCompetition createCompetition;
    private final EngageTeam engageTeam;
    private final ScheduleMatch scheduleMatch;
    private final RecordMatchResults recordMatchResults;
    private final MembersOfClub membersOfClub;

    DevelopmentData(JdbcClient jdbc, CreateClub createClub, RegisterNewMember registerNewMember,
                    CreateCompetition createCompetition, EngageTeam engageTeam, ScheduleMatch scheduleMatch,
                    RecordMatchResults recordMatchResults, MembersOfClub membersOfClub) {
        this.jdbc = jdbc;
        this.createClub = createClub;
        this.registerNewMember = registerNewMember;
        this.createCompetition = createCompetition;
        this.engageTeam = engageTeam;
        this.scheduleMatch = scheduleMatch;
        this.recordMatchResults = recordMatchResults;
        this.membersOfClub = membersOfClub;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        jdbc.sql("DELETE FROM club_relationship_license").update();
        jdbc.sql("DELETE FROM club_relationship").update();
        jdbc.sql("DELETE FROM person").update();
        jdbc.sql("DELETE FROM club_session").update();
        jdbc.sql("DELETE FROM club").update();
        jdbc.sql("DELETE FROM competition_match_board").update();
        jdbc.sql("DELETE FROM competition_match").update();
        jdbc.sql("DELETE FROM competition_team").update();
        jdbc.sql("DELETE FROM competition").update();
        Random ratings = new Random(RATING_SEED);
        Map<String, ClubId> demonstrationClubs = new LinkedHashMap<>();
        for (int club = 0; club < CLUBS.size(); club++) {
            DemonstrationClub demonstration = CLUBS.get(club);
            ClubId id = createClub.execute(demonstration.name(), LOIRET, new FfeClubId(demonstration.ffeClubId()),
                    new CommuneCode(demonstration.commune()), demonstration.registeredOffice(),
                    demonstration.playingVenue());
            registerPlayers(id, club, ratings);
            demonstrationClubs.put(demonstration.ffeClubId(), id);
        }
        playFirstRoundOfNationale4(demonstrationClubs);
    }

    /**
     * The Nationale 4 of the season, in which each demonstration club engages its first team, and its first
     * round, already played: Orléans (DEMO01) received Pithiviers (DEMO05). The date comes from the federal
     * calendar of the season; only this data knows it, the domain never does.
     */
    private void playFirstRoundOfNationale4(Map<String, ClubId> clubs) {
        CompetitionId nationale4 = createCompetition.createCompetition("Nationale 4",
                new League("Centre-Val de Loire"), BOARDS);
        Map<String, Team> teams = new HashMap<>();
        clubs.forEach((ffeClubId, club) -> teams.put(ffeClubId,
                engageTeam.engageTeam(nationale4, new competition.domain.ClubId(club.clubId()))));
        MatchId firstMatch = scheduleMatch.scheduleMatch(nationale4, 1, FIRST_ROUND_DATE, teams.get("DEMO01"),
                teams.get("DEMO05"));
        recordMatchResults.recordMatchResults(firstMatch,
                firstRoundBoards(strongestLicensedPlayers(clubs.get("DEMO01")),
                        strongestLicensedPlayers(clubs.get("DEMO05"))));
    }

    /** One board per pair: the strongest players of each club play on the first boards. */
    private static List<PlayedBoard> firstRoundBoards(List<competition.domain.FfeId> orleans,
                                                      List<competition.domain.FfeId> pithiviers) {
        return IntStream.range(0, BOARDS)
                .mapToObj(board -> new PlayedBoard(board + 1, orleans.get(board), pithiviers.get(board),
                        FIRST_ROUND_RESULTS.get(board)))
                .toList();
    }

    /** The players of the boards are those with an A license, the best rated first: only they may play. */
    private List<competition.domain.FfeId> strongestLicensedPlayers(ClubId club) {
        return membersOfClub.membersOf(club).stream()
                .filter(member -> member.licenseType() == FfeLicenseType.A)
                .sorted(Comparator.comparingInt((ClubMember member) -> member.rating().map(EloRating::rating).orElse(0))
                        .reversed())
                .limit(BOARDS)
                .map(member -> new competition.domain.FfeId(member.ffeId().value()))
                .toList();
    }

    /**
     * Ten players per club, mostly with an A license. Their names are picked so that no two players of
     * the whole set share one: the first name depends on the club and the player, the last name too, and two
     * players with the same first name always differ by their last name.
     */
    private void registerPlayers(ClubId club, int clubIndex, Random ratings) {
        for (int player = 0; player < PLAYERS_PER_CLUB; player++) {
            int rating = rating(ratings);
            registerNewMember.registerNewMember(club,
                    FIRST_NAMES.get((clubIndex * PLAYERS_PER_CLUB + player) % FIRST_NAMES.size()),
                    LAST_NAMES.get((player * 3 + clubIndex) % LAST_NAMES.size()),
                    new FfeId("DEMOJ%d%02d".formatted(clubIndex + 1, player + 1)),
                    player % 4 == 3 ? FfeLicenseType.B : FfeLicenseType.A,
                    Optional.of(new EloRating(rating)), title(rating));
        }
    }

    /** Only the strongest players hold a title, from the FIDE rating floor of each: none is rated high enough for GMI. */
    private static Optional<FideTitle> title(int rating) {
        if (rating >= 2400) return Optional.of(FideTitle.MI);
        if (rating >= 2300) return Optional.of(FideTitle.MF);
        if (rating >= 2200) return Optional.of(FideTitle.CM);
        return Optional.empty();
    }

    /**
     * Many players around 1800, a few much weaker or stronger, never outside 1300 to 2400. The seed is fixed
     * so that every run begins from the same ratings.
     */
    private static int rating(Random ratings) {
        long rating = Math.round(MEAN_RATING + RATING_SPREAD * ratings.nextGaussian());
        return (int) Math.max(LOWEST_RATING, Math.min(HIGHEST_RATING, rating));
    }
}
