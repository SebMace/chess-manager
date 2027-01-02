package contract;

import chessmoves.domain.OwnerId;
import accounts.createaccount.CreateAccount;
import accounts.domain.AccountId;
import accounts.domain.Username;
import accounts.ports.Accounts;
import accounts.security.DelegatingPasswordHasher;
import accounts.signin.SignInAttempts;
import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import chessmoves.addvariation.AddVariation;
import chessmoves.commentmove.CommentMove;
import chessmoves.domain.GameId;
import chessmoves.domain.GameResult;
import chessmoves.domain.Move;
import chessmoves.domain.MoveJudgement;
import chessmoves.domain.Players;
import chessmoves.judgemove.JudgeMove;
import chessmoves.keepgame.KeepGame;
import chessmoves.keepgame.KeptGame;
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
import clubmanagement.registermember.RegisterNewMember;
import clubmanagement.registerprospect.RegisterProspect;
import competition.createcompetition.CreateCompetition;
import competition.domain.League;
import infrastructure.ChessManagerApplication;
import org.apache.hc.core5.http.HttpRequest;
import support.ApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

/** Replays against the running back-end every interaction the front-end recorded in its Pact tests. */
@Provider("chess-manager-back")
@PactFolder("front-end/pacts")
@SpringBootTest(classes = ChessManagerApplication.class, webEnvironment = RANDOM_PORT)
@Testcontainers
class FrontEndContractTests {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18");

    private static final String NOBODY_IS_SIGNED_IN = "the account alice exists and nobody is signed in";
    private static final String PASSWORD_OF_ALICE = "the password of alice";

    @Autowired
    private Accounts accounts;
    @Autowired
    private SignInAttempts signInAttempts;
    private final CreateClub createClub;
    private final RegisterNewMember registerNewMember;
    private final CreateCompetition createCompetition;
    @Autowired
    private RegisterProspect registerProspect;
    @Autowired
    private KeepGame keepGame;
    @Autowired
    private AddVariation addVariation;
    @Autowired
    private JudgeMove judgeMove;

    @Autowired
    private CommentMove commentMove;

    FrontEndContractTests(@Autowired CreateClub createClub, @Autowired RegisterNewMember registerNewMember,
                          @Autowired CreateCompetition createCompetition) {
        this.createClub = createClub;
        this.registerNewMember = registerNewMember;
        this.createCompetition = createCompetition;
    }

    @BeforeEach
    void targetTheRunningBackEnd(PactVerificationContext context, @LocalServerPort int port) {
        context.setTarget(new HttpTestTarget("localhost", port));
    }

    /**
     * The contract records what the screens send; the session and the CSRF token are added here, as the browser and
     * Angular do. Every interaction is made by Alice, signed in, but those of a person who is not signed in yet.
     */
    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void honours_what_the_front_end_expects(PactVerificationContext context, HttpRequest request,
                                            @LocalServerPort int port) {
        ApiClient browser = new ApiClient(port);
        if (context.getInteraction().getProviderStates().stream()
                .anyMatch(state -> NOBODY_IS_SIGNED_IN.equals(state.getName()))) {
            browser.get("/api/session");
        } else {
            createTheAccountOfAlice();
            assertEquals(204, browser.signIn("alice", PASSWORD_OF_ALICE).statusCode());
        }
        request.addHeader("Cookie", browser.cookieHeader());
        request.addHeader("X-XSRF-TOKEN", browser.cookie("XSRF-TOKEN").orElseThrow());
        context.verifyInteraction();
    }

    @State(NOBODY_IS_SIGNED_IN)
    void nobodyIsSignedIn() {
        createTheAccountOfAlice();
    }

    /** The player who keeps the games of the provider states: the one the interactions are made by. */
    private OwnerId alice() {
        createTheAccountOfAlice();
        return new OwnerId(accounts.withUsername(new Username("alice")).orElseThrow().id().value());
    }

    /** Through the use case, with a password the contract knows instead of one drawn at random. */
    private void createTheAccountOfAlice() {
        if (accounts.withUsername(new Username("alice")).isEmpty()) {
            new CreateAccount(accounts, new DelegatingPasswordHasher(), () -> PASSWORD_OF_ALICE, AccountId::random)
                    .create(new Username("alice"));
        }
    }

    @State("too many wrong passwords have just been typed for the account bruno")
    void tooManyWrongPasswordsForBruno() {
        for (int attempt = 0; attempt < 5; attempt++) {
            signInAttempts.admit("bruno", "127.0.0.1");
        }
    }

    @State("the committee 45 has the club G45100")
    void theCommittee45HasTheClubG45100() {
        aClubOfTheCommittee45("Echiquier du Gâtinais", "G45100");
    }

    @State("a club already uses the FFE identifier G45200")
    void aClubAlreadyUsesTheFfeIdentifierG45200() {
        aClubOfTheCommittee45("Cercle de Montargis", "G45200");
    }

    /** Returns the identifier of the club, which Pact injects into the path of the interaction. */
    @State("the club G45300 is managed by the application")
    Map<String, Object> theClubG45300IsManagedByTheApplication() {
        return Map.of("clubId", aClubOfTheCommittee45("Montargis Échecs", "G45300").clubId().toString());
    }

    @State("the club G45301 has the member Camille Martin, a FIDE master rated 2310")
    Map<String, Object> theClubG45301HasTheMemberCamilleMartinAFideMasterRated2310() {
        ClubId club = aClubOfTheCommittee45("Cercle d'Amilly", "G45301");
        registerNewMember.registerNewMember(club, "Camille", "Martin", new FfeId("K58213"), FfeLicenseType.A,
                Optional.of(new EloRating(2310)), Optional.of(FideTitle.MF));
        return Map.of("clubId", club.clubId().toString());
    }

    @State("the club G45302 is managed by the application")
    Map<String, Object> theClubG45302IsManagedByTheApplication() {
        return Map.of("clubId", aClubOfTheCommittee45("Échecs de Châlette", "G45302").clubId().toString());
    }

    /** Returns the club where the same player is about to be registered again: not the one they are a member of. */
    @State("a member of another club already has the FFE identifier K58299")
    Map<String, Object> aMemberOfAnotherClubAlreadyHasTheFfeIdentifierK58299() {
        ClubId club = aClubOfTheCommittee45("Cavaliers de Villemandeur", "G45305");
        registerNewMember.registerNewMember(club, "Camille", "Martin", new FfeId("K58299"), FfeLicenseType.A,
                Optional.empty(), Optional.empty());
        return Map.of("clubId", aClubOfTheCommittee45("Tour de Cepoy", "G45306").clubId().toString());
    }

    @State("the club G45303 is managed by the application")
    Map<String, Object> theClubG45303IsManagedByTheApplication() {
        return Map.of("clubId", aClubOfTheCommittee45("Échiquier de Pannes", "G45303").clubId().toString());
    }

    @State("the club G45304 has the prospect Camille Martin")
    Map<String, Object> theClubG45304HasTheProspectCamilleMartin() {
        ClubId club = aClubOfTheCommittee45("Roque de Corquilleroy", "G45304");
        registerProspect.registerNewProspect(club, "Camille", "Martin", "camille@example.org");
        return Map.of("clubId", club.clubId().toString());
    }

    @State("the competition Nationale 4 of the Centre-Val de Loire league is created for the current season")
    void theCompetitionNationale4OfTheCentreValDeLoireLeagueIsCreatedForTheCurrentSeason() {
        createCompetition.createCompetition("Nationale 4", new League("Centre-Val de Loire"), 6);
    }

    /** Returns the identifier of the game, which Pact injects into the path of the interaction. */
    @State("a game of Alice Bernard against Hugo Dubois is kept")
    Map<String, Object> aGameOfAliceBernardAgainstHugoDuboisIsKept() {
        KeptGame game = keepGame.keep(alice(), List.of(new Move("e4")), new Players("Alice Bernard", "Hugo Dubois"),
                GameResult.WHITE_WINS);
        return Map.of("gameId", game.id().value().toString());
    }

    @State("a line is proposed instead of the first move of a kept game")
    Map<String, Object> aLineIsProposedInsteadOfTheFirstMoveOfAKeptGame() {
        Map<String, Object> kept = aGameOfAliceBernardAgainstHugoDuboisIsKept();
        addVariation.propose(alice(), new GameId(UUID.fromString((String) kept.get("gameId"))), 1, List.of(new Move("d4")));
        return kept;
    }

    @State("the first move of a kept game is judged good")
    Map<String, Object> theFirstMoveOfAKeptGameIsJudgedGood() {
        Map<String, Object> kept = aGameOfAliceBernardAgainstHugoDuboisIsKept();
        judgeMove.judge(alice(), new GameId(UUID.fromString((String) kept.get("gameId"))), 1, MoveJudgement.GOOD);
        return kept;
    }

    @State("the first move of a kept game is commented")
    Map<String, Object> theFirstMoveOfAKeptGameIsCommented() {
        Map<String, Object> kept = aGameOfAliceBernardAgainstHugoDuboisIsKept();
        commentMove.comment(alice(), new GameId(UUID.fromString((String) kept.get("gameId"))), 1, "Prend le centre.");
        return kept;
    }

    @State("an unfinished game is kept")
    Map<String, Object> anUnfinishedGameIsKept() {
        GameId id = keepGame.keep(alice(), List.of(new Move("e4")), new Players("Alice Bernard", "Hugo Dubois"),
                GameResult.UNKNOWN).id();
        return Map.of("gameId", id.value().toString());
    }

    @State("a game still going on is kept with its players")
    Map<String, Object> aGameStillGoingOnIsKeptWithItsPlayers() {
        GameId id = keepGame.keep(alice(), List.of(new Move("e4")), new Players("Bernard, Alice", "NN"),
                GameResult.UNKNOWN).id();
        return Map.of("gameId", id.value().toString());
    }

    @State("a game is kept by another player")
    Map<String, Object> aGameIsKeptByAnotherPlayer() {
        KeptGame game = keepGame.keep(new OwnerId(UUID.randomUUID()), List.of(new Move("e4")),
                new Players("Alice Bernard", "Hugo Dubois"), GameResult.WHITE_WINS);
        return Map.of("gameId", game.id().value().toString());
    }

    /** The states share one database: each creates its club under an FFE identifier of its own. */
    private ClubId aClubOfTheCommittee45(String name, String ffeClubId) {
        PostalAddress address = new PostalAddress("12 rue des Échecs", "45200", "Montargis");
        return createClub.execute(name, new CommitteeCode("45"), new FfeClubId(ffeClubId), new CommuneCode("45208"),
                address, address);
    }
}
