# Chess Manager

Chess Manager is a learning project built progressively with Domain-Driven Design,
Test-Driven Development and Clean / Hexagonal Architecture principles.

## Quick start: relaunch the back-end

To see in the front-end what you have just developed, restart the back-end from the checkout that
holds your changes: the main checkout or a worktree such as `../chess-manager-<topic>`. The
back-end does not reload itself, so every change to the Java code needs a restart.

1. **Check the prerequisites.** A running Docker engine (`docker version` must show a Server
   section) and Java 26 (`mvn -version`).
2. **Stop the back-end that is running** with Ctrl+C in its terminal. Only one back-end can listen
   on port 8080, and the front-end always talks to that port. If another checkout still holds it,
   find the process and stop it:

   ```sh
   lsof -nP -iTCP:8080 -sTCP:LISTEN
   kill <PID>
   ```

3. **Start the back-end** from the root of the checkout:

   ```sh
   mvn spring-boot:run
   ```

   It is ready when the log shows `Started ChessManagerApplication`, a few seconds later. Spring
   Boot starts the PostgreSQL container itself, Flyway applies any new migration, and the `dev`
   profile resets the demonstration data (see [Run the application locally](#run-the-application-locally)).
4. **Start the front-end** in a second terminal if it is not already running (`npm ci` the first
   time):

   ```sh
   cd front-end
   npm start
   ```

5. **Open <http://localhost:4200>.** The data was reset and the clubs got new identifiers, so a
   screen opened before the restart (`/clubs/<id>/members`, for example) no longer finds its
   club: go back to the home page and pick the club again. The front-end reloads its own changes
   by itself and does not need a restart.

## Product direction: an MVP about games

The current priority is an MVP that can be shown and then deployed quickly, built on games on a board
(ADR [0032](docs/adr/0032-les-parties-sur-echiquier-deviennent-la-priorite.md) and
[0038](docs/adr/0038-un-mvp-des-parties-montrable-et-deployable.md)):

1. enter a game;
2. keep it;
3. list the games kept;
4. consult and replay a game;
5. download or copy its PGN;
6. delete a game.

All six are delivered. The application is packaged for a server (see [Deployment](#deployment-in-progress)),
but not online yet. The MVP depends on no real club, on neither the FFE nor Lichess, on no club management and on no
user account. Dictating a game and photographing its score sheet may come later; nothing is built for
them.

The long-term vision remains the life of chess clubs. The club features already delivered stay
(clubs, opening hours, members, competitions), with no new slice planned for now. Games will be
linked to users, clubs and matches progressively, each link with its own use case. See
`docs/slices.md` for the backlog.

### Current limits

- Nothing is shown or answered without signing in (see [Accounts](#bounded-context-accounts)). Each
  person sees their own games only; clubs, members and competitions are still shared by all accounts.
- A game is linked to no club, player record or match.
- Anyone who has an account can see, add and change all the clubs, members and competitions.

This is acceptable for a first private beta holding only demonstration data and fictitious names.
The deployed application closes clubs and competitions (`chess-manager.clubs-and-competitions=false`).
After five failed sign-ins on one name from one address, attempts are refused for fifteen minutes (`429`).
The password of the proxy stays in place for now (ADR
[0051](docs/adr/0051-freiner-les-essais-de-connexion.md)).

Chess Decision, a personal chess-improvement tool that confronts the reasoning a player submits
about a position with the concrete resources of that position, was the product direction from
2 October 2026. It is no longer the flagship (ADR 0028): no code exists for it, and it is not
scheduled.

## Architecture decisions

The architecture decisions, why they were taken and what was rejected, are recorded as ADRs
(in French) in [`docs/adr`](docs/adr/README.md). This README describes how the code applies them.

## Bounded contexts

| Context | Package | State | Decision |
|---|---|---|---|
| Club Management | `clubmanagement` | implemented; six use cases have neither REST nor wiring yet | ADR 0002, 0014 |
| Competition | `competition` | partly implemented | ADR 0027 |
| ChessMoves | `chessmoves` | implemented | ADR 0029, 0032 |
| Accounts | `accounts` | started: accounts are created, passwords renewed, people sign in and out | ADR 0047 |
| Craft Calendar | none | decided, not created | ADR 0016 |

Chess Decision and authorization are ideas, not bounded contexts: no code and no accepted decision
creates them.

## Bounded context: Club Management

The model separates three aggregate roots:

- `Person`: personal identity (`PersonId`), names, optional email, FIDE identification and rating.
- `Club`: club identity (`ClubId`), name, and whether the application manages the club.
- `ClubRelationship`: one relationship identified by the pair `PersonId` + `ClubId`,
  its recorded status and its FFE licenses by season.

`ClubRelationship` holds identifiers, never `Person` or `Club` objects. Neither
`Person` nor `Club` contains a collection of relationships. `PROSPECT`, `MEMBER`
and `PARTNER` describe relationships, not types of people. There are no separate
bounded contexts or microservices for these aggregates.

## Bounded context: Competition

Competition handles team competitions between clubs, starting with the Nationale 4 of the Loiret.
The federal rules (A02, season 2026-2027) let each league choose six boards per team instead of
eight, so the number of boards is a datum of each competition. Its language (team engaged in a
competition, match, round, board, team composition, match sheet) differs from that of Club
Management, which speaks of clubs, people and licenses.

**Status.** Accepted boundary (ADR 0027), partly implemented: a competition can be created, the
competitions of the season consulted, and a team engaged (see [Competitions](#competitions)). No
match, composition or result exists.

Decided but not implemented: Competition is downstream of Club Management, and an anticorruption
layer will translate the members of a club (name, FFE identifier, license, rating) into the players
a captain may field. The rules of the competition (only A licenses, a player rated more than 100
points above a teammate plays ahead of them, the colors of each board) will live in its own domain.
Today `competition` depends on no class of `clubmanagement`, and ArchUnit enforces it.

## Bounded context: ChessMoves

ChessMoves handles the legality of chess moves and the course of a game: the position it starts
from (the standard position, or a FEN given by the PGN) and the moves played since. Its first use
case, *Replay a game from its PGN*, reads a PGN and returns every move with the position it leads
to, and the result the game ended with; it stores nothing. *Keep a game* stores the game entered as a PGN; the player then finds it in the list of kept games, replays it or deletes it. Its language (game, move, position, starting position) is that of neither
Club Management nor Competition, and it depends on neither.

- `chessmoves.domain` holds `Game`, which plays a move only if the rules allow it and keeps its
  moves unchanged otherwise, the `Position` and `Move` value objects, and the `ChessRules`
  interface that says what a move does to a position.
- `chessmoves.ports` holds `PgnReader`, which only reads a text, and the `RecordedGame` it returns
  (whether the moves are legal is for the rules to say), and `KeptGames`, which keeps a game as its
  PGN.
- `chessmoves.chesslib` is the only package that knows [chesslib](https://github.com/bhlangonijr/chesslib)
  (Apache 2.0, resolved from JitPack because it is not on Maven Central). It implements both
  interfaces, and ArchUnit checks that nothing else depends on the library.
- `chessmoves.persistence` implements `KeptGames` with JDBC, in the `game` table (ADR 0034).
- `chessmoves.replaygame`, `chessmoves.entergame`, `chessmoves.keepgame`, `chessmoves.keptgames` and
  `chessmoves.deletegame` are the use cases.
  *Enter a game move by move* writes down the move made on the board after those already entered; it
  stores nothing. *Keep a game* checks the moves again, then stores the complete PGN: the seven
  mandatory tags, the players' names and the result being the only ones asked for (`?` and
  `????.??.??` otherwise), and the moves closed by the result, `*` if unknown. The screen then lets
  the player download that PGN, in a file named `<white>_B_<black>_N.pgn` (`Inconnu` for a name left
  blank).

chesslib's SAN reader accepts a pawn that moves three squares, so the adapter plays a move only if it
is among the legal moves of the position. The front-end holds no chess rule (ADR 0009): the
back-end returns the position after every move.

**Status.** Validated architectural direction (ADR 0029), and the priority since ADR 0032. The
use cases are delivered end to end: `GET /api/games` and `DELETE /api/games/{id}` with the screen
`/games` (consulting a kept game opens it on `/games/consult`), `POST /api/games/moves`,
`POST /api/games/moves/to`, `POST /api/games` and `PUT /api/games/{id}` (an unfinished game saved, then taken up
again) with the screen `/games/enter`, `GET /api/games/{id}/variations` and
`PUT /api/games/{id}/variations/{insteadOf}`, `GET /api/games/{id}/judgements`, `PUT` and `DELETE /api/games/{id}/moves/{move}/judgement`,
`GET /api/games/{id}/comments`, `PUT` and `DELETE /api/games/{id}/moves/{move}/comment`
on a consulted game, and `POST /api/games/replay` with the screen
`/games/replay`, whose board is drawn by [cm-chessboard](https://github.com/shaack/cm-chessboard) (ADR 0033) with
the Wikimedia Commons pieces (CC BY-SA 3.0). See `docs/slices.md`.

## Bounded context: Accounts

Accounts holds what a person signs in with (ADR 0047): a stable identifier, a username and the hash
of a password. It knows no club, player or game, and no other context knows it.

*Create an account* is its first use case, run by the administrator as a command of the back-end:
there is no registration, screen or API for it. The command draws the password, shows it once and
keeps only its hash, made by the `DelegatingPasswordEncoder` of Spring Security (`{bcrypt}` today).
A username is a pseudonym made of unaccented letters, digits, `.`, `_` or `-`; capitals do not
matter.

On a development computer:

```sh
mvn spring-boot:run -Dspring-boot.run.arguments=--create-account=alice
```

On the server, beside the application that is running:

```sh
cd ~/chess-manager && sudo docker compose -f deploy/compose.yaml run --rm --no-deps backend --create-account=alice
```

The command starts no web server and leaves the demonstration data of the `dev` profile alone. It
exits with status 1 if the username is taken or not valid.

*Renew a password* is the same kind of command, for a lost password: it draws a new one, shows it
once and replaces the hash. The account stays the same. It exits with status 1 if there is no such
account.

```sh
mvn spring-boot:run -Dspring-boot.run.arguments=--renew-password=alice
cd ~/chess-manager && sudo docker compose -f deploy/compose.yaml run --rm --no-deps backend --renew-password=alice
```

A session already open stays open: to close it at once, for instance when someone else knows the old
password, restart the back-end (`sudo docker compose -f deploy/compose.yaml restart backend`), which
signs everyone out.

*Sign in and sign out* protects everything: every route of the API asks for a session, and the
screens show only the sign-in form to a person who is not signed in.

| Request | Answer |
|---|---|
| `GET /api/features` | `200 {"clubsAndCompetitions": ...}`, without signing in |
| `GET /api/session` | `200 {"username": ...}`, or `401` when nobody is signed in |
| `POST /api/login` with the form `username`, `password` | `204`, or `401` |
| `POST /api/logout` | `204` |

The session is held in the memory of the back-end, in an `HttpOnly`, `SameSite=Lax` cookie, `Secure`
behind HTTPS. It ends after 12 hours without a request, and when the back-end restarts. Every request
that changes something sends back, in the header `X-XSRF-TOKEN`, the token of the `XSRF-TOKEN` cookie
(CSRF). Repeated sign-in attempts are not slowed down yet: this must be done before going online.

*Private games* (ADR 0047): a kept game belongs to the person who kept it, as their session says,
never as the request says. The game of another person does not exist for them. Games kept before
accounts have no owner and are not shown, until they are given to an account: on a server with
`sudo deploy/attach-games.sh USERNAME`, on a development computer with:

```sh
docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -c "UPDATE game SET owner_id = (SELECT id FROM account WHERE username = \'alice\') WHERE owner_id IS NULL"'
```

## Planned bounded context: Craft Calendar

Craft Calendar is a generic calendar and scheduling bounded context. Chess Manager is its first
consumer, through the opening hours of a club, but it is meant to serve other applications
too: a wealth-management advice application, a personal agenda, and so on. It therefore never
depends on chess: it knows neither clubs, players, the FFE, tournaments nor memberships. Its
language will grow from calendars, events, recurrences, time slots and exclusion periods, and
only as far as a requested use case demands it.

**Status.** This is a validated architectural direction, not existing code yet. The slice
*Define the opening hours of a club* depends on the `ClubCalendar` port. No example asks yet for
calendar behavior (dates of occurrence, exclusions, export), so Club Management stores the
sessions itself (`JdbcClubCalendar`): Craft Calendar would only have stored the same data under
other names. It will be extracted behind the same port when an example needs real calendar
behavior; the use case and the domain will not change.

### Context map

The two contexts do not share their models. Club Management says "the club opens every Friday
from 20:00 to 22:00 for free play, at its playing venue"; Craft Calendar will say something like
"weekly recurrence, Friday, 20:00–22:00, at this address". The translation is explicit and lives
in one adapter.

```mermaid
flowchart LR
    subgraph upstream["Upstream"]
        CC["<b>Craft Calendar</b><br/>generic calendar<br/><i>Open Host Service<br/>+ Published Language</i>"]
    end
    subgraph downstream["Downstream consumers"]
        CM["<b>Club Management</b><br/>Chess Manager<br/><i>Anticorruption Layer</i>"]
        WA["Wealth-management advice<br/><i>possible consumer</i>"]
        PA["Personal agenda<br/><i>possible consumer</i>"]
    end
    CC -- "U → D" --> CM
    CC -. "U → D" .-> WA
    CC -. "U → D" .-> PA
```

- **Craft Calendar is upstream, as an Open Host Service with a Published Language.** It serves
  several consumers and bends to none of them: it publishes one protocol, in its own language.
- **Club Management is downstream, behind an Anticorruption Layer**: its `ClubCalendar` port and
  an adapter translate club concepts (sessions, activities, the playing venue of the club) into
  the published language, and back. The `Club` aggregate never depends on a Craft Calendar class
  and computes no recurrence.
- **Rejected relationships.** *Conformist*: the club model would end up speaking in recurrences.
  *Shared Kernel*: it would tie the life cycles of both contexts and forbid extracting Craft
  Calendar. *Partnership*: it assumes two teams releasing in step, which makes no sense for a
  generic context. *Separate Ways*: the need is real.
- *Customer–Supplier* describes how the work is organized (the chess needs drive the backlog of
  Craft Calendar), not how the models relate.

### Dependency direction inside the modular monolith

A bounded-context boundary is not a deployment boundary. Both contexts will live in the same
Spring Boot application and the same JVM, with no shared transaction: Club Management calls
Craft Calendar as if the call were already remote.

```mermaid
flowchart LR
    subgraph clubmanagement["clubmanagement"]
        UC["DefineOpeningHours<br/><i>use case</i>"] --> PORT["ClubCalendar<br/><i>port</i>"]
        ADAPTER["Craft Calendar adapter<br/><i>anticorruption layer, planned</i>"] -. implements .-> PORT
    end
    subgraph craftcalendar["craftcalendar (planned)"]
        API["published entry points<br/>and types"]
    end
    ADAPTER --> API
```

Only the adapter may depend on Craft Calendar, and only on what it publishes; Craft Calendar
never depends on `clubmanagement`. ArchUnit will enforce both rules once the `craftcalendar`
package exists.

### Path to a separate back-end

The boundaries are drawn so that Craft Calendar can be extracted later without rewriting the
domain of Club Management:

1. **In-process call**: the adapter calls the public Java entry points of Craft Calendar.
2. **Separate Maven module**: Club Management depends only on the published artifact, so the
   compiler guards the boundary.
3. **HTTP API**: Craft Calendar exposes its published language over HTTP, checked by a contract
   test; an HTTP adapter implements the same `ClubCalendar` port. Only the wiring changes.
4. **Separate deployment**: its own application and its own PostgreSQL database; outbound
   adapters such as Google Calendar or iCalendar belong to Craft Calendar.

Out of scope for now: excluding school holidays (Chess Manager would translate commune →
academy → zone → holiday periods into generic exclusion periods; Craft Calendar knows none of
them), and subscribing to the calendar of a club from an external agenda.

## Relationship and affiliation rules

- A person can be a prospect of several clubs before obtaining a license.
- Recording an A or B license makes the person a member of that club and affiliates
  them for the current season, including when registration happens during the season.
- A person cannot be affiliated with two clubs in the same season.
- Recording a license ends that person's other prospect relationships by default.
  An explicit request can instead preserve selected relationships as `PARTNER`.
- An affiliated person cannot be registered as a prospect of any club for that season.
- The relationship has one recorded status; it cannot be both prospect and member.
- Relationships belonging to other people are unaffected.
- Earlier seasonal affiliations are retained when a person changes club in a later
  season. Repeating the same affiliation preserves it; no new season is implicitly licensed.
- A partnership can be recorded with a club without licensing the person there and
  without changing their affiliation elsewhere.
- A person licensed for the season with a club the application does not manage is an
  external player. A club unknown to the application is, by definition, not managed.

The use cases receive the current `Season` explicitly. Calendar boundaries have not
been specified, so no calculation from today's date is implemented. The recorded
relationship status describes its last transition; current seasonal affiliation is
queried from the licenses for the requested season. Partnership termination and whether
a member may also be a partner of the same club are outside this slice. What an external
player may access once logged in belongs to a future authorization context, not to Club
Management.

### FFE identity and license renewal

These rules were stated by the club; only the first one is implemented, by
*Register a new member*. The others wait for their own slice.

- A person known as licensed by the FFE necessarily has a personal and stable FFE
  identifier, and is a member, for the season of their license, of the club in which they
  were registered. The FFE identifier comes with the first A or B license and never changes
  afterwards; a person who has never been licensed has none.
- A season starts at the start of the school year ("rentrée scolaire"), which has no fixed day.
- A license can be taken at any time during the season, as a renewal or as a new
  registration. Nothing may block it: the renewal dates below only trigger reminders and
  status changes, never a refusal.
- On 15 October, every member of the previous season who has not yet renewed their license
  with the club is reminded by email. A member who has already licensed with another club is
  not reminded: they become a partner of the club they left if they agree.
- At the end of October, the members who have still not renewed are reminded again.
- At the renewal deadline, a date the club chooses arbitrarily at the beginning of November
  (by then nearly every player has renewed), a member who has not answered is looked for in
  the other clubs, managed by the application or not:
  - licensed with another club: they become a partner of the club they left if they agree;
  - licensed nowhere: they become a prospect of the club again.
- A prospect or a partner who takes a license later in the season becomes a member again.

Modeling direction, to be confirmed by examples:

- Becoming a prospect again is a domain event of Club Management, a completed business fact
  such as `MembershipLapsed`, produced when the relationship changes from member to prospect.
- The passage of time is not a Club Management event. The reminder dates and the renewal
  deadline are dates of the season, which Craft Calendar will hold without knowing what a
  license is; it will tell that a date has been reached, in its published language. Through
  its anticorruption layer, Club Management turns that into its own decisions: find the
  members who have not renewed, remind them, let their membership lapse.
- Sending the email is not a domain event but a reaction to one, carried out by an outbound
  adapter (the future Notifications theme).
- The application learns that a player has licensed with a club it does not manage only when
  the player says so: without the FFE's written authorization, its data cannot be reused.
- A partnership with the club a player left needs the player's agreement and the approval of
  the president of that club. That approval is granted by default: the president has to
  object for the player not to become a partner. `change_club.feature`, which says a request
  alone is not enough, is to be rewritten when its slice starts.

## Application boundary and persistence

`RegisterProspect` records a new person's names and email and a prospect relationship,
or registers an existing person with another club. Internal identity generation is
supplied to the use case so tests can use deterministic IDs.

`RegisterLicense` records a license for the supplied current season and coordinates
the consequences for other prospect relationships. `ClubAffiliations` holds the
cross-club business rules (one club per season and prospect eligibility).

`RegisterPartnership` records a partnership with a club. `IsExternalPlayer` answers
whether a person is an external player for a season, from their affiliation and the
club it refers to.

The use cases of Club Management depend on core-owned ports: `PersonRepository`,
`ClubRelationshipRepository`, `ClubRepository`, `ClubCalendar`, `ClubMembers`, `ClubProspects`,
`Communes` and `DeliveryTowns`. PostgreSQL implements the first six; `Communes` and `DeliveryTowns` are read from
the INSEE and La Poste files. `PersonRepository` and `ClubRelationshipRepository` run the same
contract tests as their in-memory fakes (`PersonRepositoryContract` and
`ClubRelationshipRepositoryContract`). For these two, only what registering a member or a prospect needs is
implemented for PostgreSQL:

- `JdbcPersonRepository` stores the names, the email, the FFE identifier, the rating and the FIDE title
  of a person. The FIDE identifier is not stored yet, and a `Person` that carries one loses it
  silently. So does a licensed person with an email when they are read back: no use case gives them
  one yet, the first license of a prospect will;
- `JdbcClubRelationshipRepository` saves and finds a relationship; `findByPerson` and `delete` throw
  `UnsupportedOperationException`, because no use case wired to PostgreSQL calls them;
- `save` is a plain `INSERT`: unlike the fakes, saving the same person or relationship twice fails.

`ClubCalendar` holds the opening hours of a club, as a set of sessions. Its in-memory fake and
its PostgreSQL implementation, `JdbcClubCalendar`, run the same tests (`ClubCalendarContract`),
so the fast tests that rely on the fake can be trusted. Defining the opening hours replaces the
previous sessions: `JdbcClubCalendar` deletes and inserts them in one transaction, so that a
failure in between cannot leave a club with no or partial opening hours. No test forces that
failure; it is a design decision, not a proven behavior. The transaction belongs to the adapter,
because the use case must not depend on Spring.

`ClubRelationship` is immutable. `registerLicense` returns a new state with the same
identity; the application must save that state. The fake keys records by the two IDs.
Application tests use the same repository for setup, action and assertions and reread
persisted state. Removing `save()` was checked to make the membership test fail.

`JdbcClubRelationshipRepository` reads a relationship back by replaying its stored licenses and
status through the domain's own operations (`registerLicense`, `registerPartnership`), so that the
domain needs no constructor shaped for the database. That holds for the states the domain can
reach today; a new status or transition will have to be replayed too.

`RegisterNewMember` and `RegisterProspect` save the person and then their relationship with the
club: the two saves succeed or fail together. The transaction is not in the use case, which must not depend on Spring,
nor in an adapter, since two adapters are involved: `infrastructure.TransactionalRegisterNewMember`
runs the use case in one transaction, and `TransactionalRegisterProspect` does the same. `TransactionalRegisterNewMemberTests` forces a failure after
the first save and checks that no trace of the person remains.

`ClubMembers` is a read-only port: the members of a club for a season, as `ClubMember` read
records (names, FFE identifier, license type, and the rating and FIDE title if any). It is a port of
its own because the list joins a person and their relationship with the club, which no aggregate holds. `JdbcClubMembers`
implements it with one query, sorted by last name then first name. `ClubProspects` does the same for
the prospects of a club (names, and the email if any).

## Walking skeleton: create a club over HTTP

Creating a club is the first use case wired end to end, from HTTP to PostgreSQL:

```
POST /api/clubs {"name": "Montargis"}  →  201 Created, Location: /api/clubs/<id>
```

| Package | Role |
|---|---|
| `clubmanagement.createclub.rest` | `CreateClubController` translates the HTTP request into a call to `CreateClub`. |
| `clubmanagement.createclub` | `CreateClub` saves a club managed by the application and returns its `ClubId`. |
| `clubmanagement.persistence` | `JdbcClubRepository` implements `ClubRepository` with SQL through Spring's `JdbcClient`. |
| `infrastructure` | `ChessManagerApplication` starts Spring Boot; `ClubConfiguration` wires the objects explicitly. |

The domain, the ports and the use cases carry no Spring annotation; Spring objects are
declared as `@Bean`s in `infrastructure`. In production, `CreateClub` receives random UUIDs.
See [Code organization: vertical slices](#code-organization-vertical-slices) for the whole layout.

The database schema is versioned by Flyway in `src/main/resources/db/migration`
(`V1__create_club_table.sql`). Flyway applies the missing migrations, in order, when the
application starts; an applied migration is never edited, a change is a new `V<n>` file.

Authentication is deferred: nothing checks yet that the caller is an administrator.

### Run the application locally

With a running Docker engine and Java 26:

```sh
mvn spring-boot:run
```

Spring Boot starts the PostgreSQL 18 service described in `compose.yaml`, connects to it,
and Flyway migrates the schema; the application listens on port 8080. Neither the application nor the
database can be reached from another device: both listen to this computer only. To use it, create an
account once (see [Accounts](#bounded-context-accounts)): the `dev` profile keeps it from one start
to the next. The credentials in
`compose.yaml` only protect this local container. Docker Compose support is a
development-only dependency and is skipped during tests, which use Testcontainers.

`mvn spring-boot:run` activates the `dev` profile: at each start, `DevelopmentData` empties
the tables and creates **fictitious** clubs of the Loiret committee (45) through the use cases —
eight clubs, `DEMO01` to `DEMO08`, each with ten fictitious players (FFE identifiers `DEMOJ101` to
`DEMOJ810`), so that an interclub competition between them takes seven rounds. The players are
rated from 1300 to 2400, many of them around 1800, with the same ratings at every start. The
strongest hold a FIDE title, from the FIDE rating floor of each (CM 2200, MF 2300, MI 2400). The eight clubs
also engage a team (number 1) in the Nationale 4 of the Centre-Val de Loire league for the current season,
created by the same data. Anything created during a session, players included, is therefore lost at the
next start. Real club names, FFE
identifiers and people are personal or FFE data and must not be committed. No other profile
creates or deletes data. The games kept are the exception: the `dev` profile never empties them.

```sh
curl -i -X POST localhost:8080/api/clubs -H 'Content-Type: application/json' -d '{
  "name": "Échiquier de Montargis", "committeeCode": "45", "ffeClubId": "DEMO09", "communeCode": "45208",
  "registeredOffice": {"street": "1 rue du Marché", "postcode": "45200", "town": "Montargis"},
  "playingVenue": {"street": "1 rue du Marché", "postcode": "45200", "town": "Montargis"}}'
```

## Opening hours of a club

The opening hours of a club are a set of weekly *sessions*: a day, a start time and an end time.

- A session may be for an activity, or for none. Activities form an open list: the screen
  proposes "jeu libre", "cours adultes" and "cours enfants", and a club may type others.
- A session takes place at any address; by default, at the playing venue of the club. That
  default is a reference, not a copy of the address: if the club moves its playing venue, the
  session follows it.
- Sessions may overlap, and their order does not matter.
- The administrator defines all the sessions at once: the new ones replace the previous ones.

```
GET /api/clubs/<id>/opening-hours   →  200 [{"day": "FRIDAY", "from": "20:00", "to": "22:00",
                                             "activity": "jeu libre", "venue": null}, …]
PUT /api/clubs/<id>/opening-hours   →  204 (a missing venue means the playing venue of the club)
```

## Members of a club

A member is a licensed player registered with a club for the current season.

- Registering a new member creates the person, with their personal FFE identifier (unique), and
  their membership of the club, with the type of their license, A or B. The FFE identifier comes
  with the first license and never changes.
- The FFE rating (Elo) of the player is optional: an unrated player is not a player rated zero. The
  members table shows it in an Elo column, and NC for an unrated player. A negative rating is refused.
- A FIDE title (CM, MF, MI or GMI) is an optional mention: the table shows it as a badge next to the
  name of the player, not as a column. Women's titles are not modelled.
- The members of a club are the players whose license for the current season is with that club,
  sorted by last name then first name. A player whose license dates only from a previous season is
  not listed.
- The current season is a constant, 2026-2027, in `ClubConfiguration`: the season starts at the
  start of the school year, which has no fixed day, so it is not computed from the date.

```
POST /api/clubs/<id>/members   {"firstName": "Camille", "lastName": "Martin", "ffeId": "K58213",
                                "licenseType": "A", "elo": 2310, "fideTitle": "MF"}
                                →  201 (no Location header)
GET  /api/clubs/<id>/members   →  200 [{"firstName": "Camille", "lastName": "Martin",
                                        "ffeId": "K58213", "licenseType": "A", "elo": 2310,
                                        "fideTitle": "MF"}, …]
```

`elo` is null for a player who is not rated, and `fideTitle` for a player without a title. A blank FFE
identifier, an unknown license type, a negative rating or an unknown title is refused with 400. An FFE identifier that is
already registered, or an unknown club, is refused by the database, so the answer is 500 today:
see the open questions in `docs/slices.md`. As everywhere, nothing checks yet that the caller is
an administrator.

## Competitions

*Create a competition*, *Consult the competitions of the season* and *Engage a team in a
competition* are the slices of the Competition context (ADR 0027) delivered so far. The application
creates a competition and lists those of the current season, through two screens of the front-end.
A team is engaged by a use case only, without REST nor screen: the development data calls it. A
competition cannot be opened on its own yet.

- A competition has a name, the Ligue that organizes it and a number of boards per team. Its
  season is the current season of the application (ADR 0025).
- The number of boards is strictly positive: a request with fewer than one board, or with none, is
  refused with 400 (`CompetitionNeedsAtLeastOneBoard`).
- The Ligue is designated by its name for now. Choosing it from a list will come with a slice of
  club management.
- A request without a name or without an organizing Ligue is refused with 400. An empty name or
  Ligue is not refused yet.
- The list shows the current season (ADR 0025) and, under it, the competitions of that season only,
  sorted by name then by Ligue, ignoring accents and capitals. A season without any competition is
  still shown, with an empty list. A competition has no identifier in the list yet: no screen needs
  it.
- A team is a club and a number: the teams of a club are numbered from 1 in the order they are
  engaged, in each competition.
- The `competition` and `competition_team` tables have no foreign key to the club tables, and the
  `dev` profile empties them at each start.

```
POST /api/competitions   {"name": "Nationale 4", "organizingLeague": "Centre-Val de Loire",
                          "boards": 6}
                         →  201 Created, Location: /api/competitions/<id>
```

```
GET /api/competitions    →  200 {"season": {"yearBegin": 2026, "yearEnd": 2027},
                                 "competitions": [{"name": "Nationale 4",
                                                   "organizingLeague": "Centre-Val de Loire",
                                                   "boards": 6}]}
```

No endpoint serves that `Location` yet. The Pact contract records both interactions, stated by
`front-end/src/app/competition/http/http-competitions.spec.ts`: for the creation the front-end
relies on the 201 only, and treats any other answer as a failure; for the list it relies on the
season and, for each competition, its name, its organizing Ligue and its boards, after the provider
state "the competition Nationale 4 of the Centre-Val de Loire league is created for the current
season". As everywhere, nothing checks yet that the caller is an administrator.

## Front-end (Angular)

The Angular 22 application in `front-end/` is a separate npm project, not built by Maven.
It opens on the clubs managed by the application in a departmental committee: the
administrator types the number of their department and is shown each club with its commune
and its FFE identifier, sorted by name. A link leads to the French screen where the
administrator creates a club and is told whether the club has been created. Each club of the
list leads to its opening hours: the administrator sees the sessions already defined, adds or
removes sessions, and saves them all at once. Each club of the list also leads to its members: one
screen shows the members of the club, with their Elo, and registers a licensed player with their
first name, last name, FFE identifier, license type and, optionally, Elo, then tells the
administrator that they are now a member and shows them in the list. Another link, "Créer une
compétition", leads to the screen that creates a competition from its name, its organizing Ligue and
its number of boards, at `/competitions/new`: it asks for a missing name or Ligue and for a whole
number of boards of at least 1, then tells the administrator whether the competition has been
created. The link "Compétitions" leads to the competitions of the current season, at
`/competitions`: the season in the heading, then each competition with its Ligue and its number of
boards, or a notice when the season has none. It needs Node.js 22.22, 24.15 or 26 and npm.

Three more screens handle games: "Rejouer une partie" (`/games/replay`), "Saisir une partie"
(`/games/enter`) and "Mes parties" (`/games`), from which a kept game is consulted on
`/games/consult`.

| File | Role |
|---|---|
| `src/app/club-management/clubs-of-committee/clubs-of-committee.ts` | `ClubsOfCommittee` component: the clubs of the committee the administrator asks for. |
| `src/app/club-management/create-club/create-club.ts` | `CreateClub` component: the form and the creation outcome. |
| `src/app/club-management/create-club/commune-search.ts` | The communes matching what the administrator types. |
| `src/app/club-management/define-opening-hours/define-opening-hours.ts` | `DefineOpeningHours` component: the sessions of a club, with their activity and their venue. |
| `src/app/club-management/members-of-club/members-of-club.ts` | `MembersOfClub` component: the members of a club and the form that registers a licensed player. |
| `src/app/club-management/ports/members.ts` | `Members` port: the members of a club and the registration of a new one. |
| `src/app/club-management/http/http-members.ts` | `HttpMembers` adapter: implements `Members` over the REST API. |
| `src/app/club-management/ports/opening-hours.ts` | `OpeningHours` port: read and define the opening hours of a club. |
| `src/app/club-management/http/http-opening-hours.ts` | `HttpOpeningHours` adapter: implements `OpeningHours` over the REST API. |
| `src/app/club-management/ports/clubs.ts` | `Clubs` port: what the club screens need, with no HTTP detail. |
| `src/app/club-management/ports/communes.ts` | `Communes` port: the communes of a departmental committee. |
| `src/app/club-management/http/http-clubs.ts` | `HttpClubs` adapter: implements `Clubs` over the REST API. |
| `src/app/club-management/http/http-communes.ts` | `HttpCommunes` adapter: implements `Communes` over the REST API. |
| `src/app/club-management/postal-address/` | The fields of a postal address and what makes it incomplete. |
| `src/app/club-management/ports/towns.ts` | `Towns` port: the towns and postcodes of La Poste. |
| `src/app/club-management/http/http-towns.ts` | `HttpTowns` adapter: implements `Towns` over the REST API. |
| `src/app/chess-moves/replay-game/replay-game.ts` | `ReplayGame` component: goes through a game from its PGN. |
| `src/app/chess-moves/enter-game/enter-game.ts` | `EnterGame` component: enters a game move by move and keeps it. |
| `src/app/chess-moves/kept-games/kept-games.ts` | `KeptGames` component: the games kept, to consult or delete. |
| `src/app/chess-moves/board/chess-board.ts` | Draws a position; the only file that depends on `cm-chessboard`. |
| `src/app/chess-moves/navigation/`, `notation/`, `download-help/` | Shared by the game screens: move buttons, French notation and PGN file, download help. |
| `src/app/chess-moves/ports/games.ts` | `Games` port: what the game screens need, with no HTTP detail. |
| `src/app/chess-moves/http/http-games.ts` | `HttpGames` adapter: implements `Games` over the REST API. |
| `src/app/competition/create-competition/create-competition.ts` | `CreateCompetition` component: the form and the creation outcome. |
| `src/app/competition/competitions-of-season/competitions-of-season.ts` | `CompetitionsOfSeason` component: the season and its competitions. |
| `src/app/competition/ports/competitions.ts` | `Competitions` port: what the competition screens need, with no HTTP detail. |
| `src/app/competition/http/http-competitions.ts` | `HttpCompetitions` adapter: implements `Competitions` over the REST API. |
| `src/app/app.routes.ts` | The clubs of a committee at `/`, the creation of a club at `/clubs/new`, the opening hours of a club at `/clubs/<id>/opening-hours`, the members of a club at `/clubs/<id>/members`, the prospects of a club at `/clubs/<id>/prospects`, the competitions of the season at `/competitions`, the creation of a competition at `/competitions/new`, the games at `/games`, `/games/replay`, `/games/consult` and `/games/enter`. |
| `src/app/app.config.ts` | Provides the router and wires `Clubs`, `Communes`, `Competitions`, `Games`, `Members`, `OpeningHours`, `Prospects` and `Towns` to their HTTP adapters. |

As in the back-end, each slice has its own folder named after its use case (`create-club`);
the ports and their HTTP adapters are shared by the slices of a bounded context (`club-management`,
`competition`, `chess-moves`).

The front-end holds no business rule; they stay in the back-end.

With the back-end running (`mvn spring-boot:run`):

```sh
cd front-end
npm ci
npm start
```

Open <http://localhost:4200>. During development, `proxy.conf.json` forwards `/api`
to the back-end on port 8080, so the browser only talks to port 4200 and the back-end
needs no CORS configuration. Every REST controller is served under `/api`
(`infrastructure.WebConfiguration`), so the paths of the API never collide with the paths of the
screens: reloading `/clubs/new` shows the screen instead of calling the API.

Component tests use Vitest with jsdom (no browser); the server is simulated with
Angular's `HttpTestingController`:

```sh
npm test -- --watch=false
npm run build
```

## Deployment (in progress)

`deploy/` holds the deployed application ([ADR 0041](docs/adr/0041-heberger-chess-manager-sur-un-serveur-prive.md)):
a Caddy proxy, the only service with published ports, which asks for a name and a password on all of
`/chessmanager/`, serves the front-end and passes `/chessmanager/api/` to the back-end; the back-end,
which asks each person to sign in with their account; and PostgreSQL. It never activates the `dev`
profile.

With a running Docker engine, this starts it from an empty database under its own Compose project,
checks it, then removes it. With `--keep`, it waits so that you can try it at the address it prints:

```bash
deploy/check.sh --keep
```

`deploy/check.sh` needs Docker Compose 2.24.4 or later. CI runs it on every pull request, after
`deploy/guards-test.sh`.

### On the server

The steps to go online, in French, are in [docs/mise-en-ligne.md](docs/mise-en-ligne.md). On an
Ubuntu server, `sudo deploy/install.sh DOMAIN NAME` installs the tools, writes the two files below,
gives a first access and starts the application; `sudo deploy/add-user.sh NAME` adds another.
`deploy/install-test.sh`, run by CI, installs for real from a copy of the repository. On such a
server, run `docker` and the scripts below with `sudo`.

Two files that are never committed say how to run it. `deploy/.env`:

```
SITE_ADDRESS=chess.sebastienmace.fr
POSTGRES_PASSWORD=a-long-random-password
```

`SITE_ADDRESS` is the domain alone. With `:80` or `http://`, passwords would travel in clear.

`deploy/users` holds one line per person, their name then the hash of their password. Passwords are
drawn at random, at least 20 characters long, and never chosen by hand:

```bash
openssl rand -base64 18
docker run --rm -it caddy:2 caddy hash-password
```

Only their owner may read both files:

```bash
chmod 600 deploy/.env deploy/users
```

Then, from the repository root, where `deploy/.env` is found without `--env-file`:

```bash
docker compose -f deploy/compose.yaml up -d --build
```

To add or withdraw an access, edit `deploy/users`, then restart the proxy: until then, nothing
changes, and a withdrawn person still comes in.

```bash
docker compose -f deploy/compose.yaml restart proxy
```

To install a new version, identified by a Git tag, or to go back to the previous one, follow
[docs/mettre-a-jour.md](docs/mettre-a-jour.md) (in French).

Never add `--volumes` to `down`: it deletes the database.

### Checks after the first deployment

The local check cannot see these. From a machine other than the server, with the real domain:

| Check | Command | Expected |
|---|---|---|
| Plain HTTP is redirected | `curl -sI http://DOMAIN/chessmanager/api/games` | `308`, to `https://` |
| The certificate is valid and access is closed | `curl -sI https://DOMAIN/chessmanager/api/games` | `401`, no certificate error |
| The application asks to sign in | `curl -s -o /dev/null -w '%{http_code}' -u NAME https://DOMAIN/chessmanager/api/games` | `401` |
| The database is closed | `nc -zv -w 3 DOMAIN 5432` | no connection |
| The back-end is closed | `nc -zv -w 3 DOMAIN 8080` | no connection |
| Both passwords are asked for | open `https://DOMAIN/chessmanager/` | a prompt, then the sign-in form, then the application |

The proxy is limited to one core, so that a flood of password attempts leaves the rest of the server
running. It does not block the attacker: during a flood, people already in wait longer.

Not there yet: blocking repeated password or sign-in attempts, and HSTS.

### Backups

Once a day, `deploy/backup.sh` exports the database, encrypts it and sends it to a private bucket of
Scaleway Object Storage in Paris ([ADR 0043](docs/adr/0043-sauvegarder-la-base-chiffree-chez-scaleway.md)).
`deploy/backup-test.sh`, run by CI, does it for real against a stand-in storage, destroys the database,
restores it and compares. It does not prove anything about Scaleway itself.

**Once, before the first backup.** Confirm the prices on Scaleway's
[pricing page](https://www.scaleway.com/en/pricing/storage/) before creating anything.

1. On your own computer, not on the server: `age-keygen -o chess-manager-backup.key`. Keep this file
   in your password manager and in one other safe place. **Without it, no backup can be read.** The
   line `public key: age1...` is what the server gets.
2. In the Scaleway console, in a project of its own: create a private bucket in Paris, enable
   versioning, and add a lifecycle rule that expires current versions after 30 days and non-current
   versions after 7 days.
3. Create an IAM application whose policy holds `ObjectStorageObjectsWrite` only, on that project,
   and an API key for it.
4. Create a check on [healthchecks.io](https://healthchecks.io) with a period of one day, which emails
   you. Confirm its plan and price too.
5. On the server: `sudo apt-get install age curl`, then `deploy/.env.backup`, readable by its owner
   only (`chmod 600`):

```
BACKUP_URL=https://s3.fr-par.scw.cloud/YOUR_BUCKET
BACKUP_REGION=fr-par
BACKUP_ACCESS_KEY=...
BACKUP_SECRET_KEY=...
BACKUP_RECIPIENT=age1...
BACKUP_PING_URL=https://hc-ping.com/...
```

6. Run `sudo deploy/backup.sh` once and check the file in the console. Then run
   `sudo deploy/install.sh DOMAIN NAME` again: it schedules the backup every night, in
   `/etc/cron.d/chess-manager-backup`.

Keep a copy of `deploy/.env`, `deploy/users` and `deploy/.env.backup` in your password manager: the
backups hold the database only.

**Every week**, look at the bucket: the latest file is at most a day old.

### Recovering the data

On the server that runs the application, or on a new one set up as above:

1. Download the backup to restore from the Scaleway console, and copy it to the server with the
   private key, into your home folder, not into the repository. **If the server may have been broken
   into, never give it the key: rebuild a new one.**
2. Stop the application, and start the database alone:

```bash
docker compose -f deploy/compose.yaml stop backend proxy
docker compose -f deploy/compose.yaml up -d --wait postgres
```

3. Only if the database already holds data, empty it. This deletes the current games: run
   `deploy/backup.sh` first if it still works. First prove that the key opens the backup, and stop
   here if this command fails:

```bash
age --decrypt --identity ~/chess-manager-backup.key --output /dev/null ~/chess-manager-DATE.dump.age
```

Then empty it:

```bash
docker compose -f deploy/compose.yaml exec -T postgres dropdb --username chess_manager --force chess_manager
docker compose -f deploy/compose.yaml exec -T postgres createdb --username chess_manager chess_manager
```

4. Restore, start the application, check the games, then delete the private key from the server:

```bash
deploy/restore.sh ~/chess-manager-DATE.dump.age ~/chess-manager-backup.key
docker compose -f deploy/compose.yaml up -d
rm ~/chess-manager-backup.key ~/chess-manager-DATE.dump.age
```

**Before inviting the first tester**, do this once with a backup downloaded from Scaleway, and make a
backup fail on purpose to receive the alert.

## Contract tests between the front-end and the back-end

The front-end and the back-end are checked against a shared contract with
[Pact](https://docs.pact.io/) (consumer-driven: the front-end states what it uses).

- **Consumer side**: the specs of the HTTP adapters (`front-end/src/app/*/http/*.spec.ts`)
  run the real adapter against the Pact mock server and record each interaction in
  `front-end/pacts/chess-manager-front-chess-manager-back.json`. This file is committed.
  These specs share `front-end/src/testing/front-end-contract.ts`, so that they all write to
  the one contract the back-end verifies. Test files run one after the other
  (`vitest-base.config.mts`): run in parallel, they would overwrite each other's interactions.
- **Provider states**: an interaction can start from a business situation (`given(...)`), set up
  by the matching `@State` method of `FrontEndContractTests` through the use cases, never
  directly in the database. When the back-end generates a value the interaction needs, such as
  the identifier of a club, the `@State` method returns it and the consumer spec refers to it
  with `MatchersV3.fromProviderState`.
- **Provider side**: `contract.FrontEndContractTests` starts the back-end (with PostgreSQL in
  Testcontainers) and replays every recorded interaction against it; it runs with `mvn test`,
  without Node.

After changing an HTTP adapter or its spec, regenerate the contract from scratch (Pact merges
interactions into an existing file, so a removed interaction would otherwise linger) and commit it:

```sh
cd front-end
rm -rf pacts && npm test -- --watch=false
```

The CI regenerates the contract the same way and fails if it differs from the committed file.
Pact's anonymous usage metrics are disabled (`PACT_DO_NOT_TRACK`, `pact_do_not_track`), as is
the install-time analytics of its Scarf dependency (`scarfSettings` in `package.json`).

## Personal identity and FFE licenses

Personal equality depends on `PersonId`, not names. A person can exist without a
license or FIDE identifier. Replacing an assigned FIDE identifier is rejected;
non-positive FIDE IDs and negative ratings are rejected as before.

The FFE identifier belongs to the person, not to a license: a person receives it with
their first A or B license (`Person.licensedPlayer` for a player unknown to the
application, `takesFirstLicense` for a prospect) and keeps it for good; a person never
licensed has none. A club relationship records only the license type for each season,
and only a licensed player can be a member. Blank FFE IDs are rejected and supplied values
are preserved without an invented federation-specific format. Invalid license requests
preserve saved state. A valid license type can replace the one recorded for the same season.

Taking the license of a new season in the same club is a renewal (`renewLicenseOf`);
taking it in another club is a transfer ("mutation"), which is not a renewal.

The existing value objects remain in `clubmanagement/domain/member/vo` to limit package movement.
The former `Member` entity and `MemberId` have been replaced by `Person` and `PersonId`;
license and affiliation behavior now belongs to club relationships.

## Code organization: vertical slices

The back-end is organized by vertical slice inside each bounded context. A slice is one use case,
named after it, with its refusals and its inbound adapter.

```
clubmanagement/
  domain/                  shared model: Club, ClubRelationship, Person, value objects
  ports/                   shared ports: ClubRepository, ClubRelationshipRepository, ClubCalendar, ClubMembers (with ClubMember), Communes, DeliveryTowns, PersonRepository
  createclub/              CreateClub, its refusals, rest/CreateClubController
  defineopeninghours/      DefineOpeningHours, rest/DefineOpeningHoursController
  openinghoursofclub/      OpeningHoursOfClub, rest/OpeningHoursOfClubController
  communesofcommittee/     CommunesOfCommittee, rest/CommunesOfCommitteeController
  clubsofcommittee/        ClubsOfCommittee, ClubOfCommittee, rest/ClubsOfCommitteeController
  isexternalplayer/        IsExternalPlayer
  recordperson/            RecordPerson
  registerlicense/         RegisterLicense
  registerpartnership/     RegisterPartnership
  registerprospect/        RegisterProspect
  registermember/          RegisterNewMember, rest/RegisterNewMemberController
  membersofclub/           MembersOfClub, rest/MembersOfClubController
  townsofpostcode/         TownsOfPostcode, rest/TownsOfPostcodeController
  postcodesoftown/         PostcodesOfTown, rest/PostcodesOfTownController
  townsofcommune/          TownsOfCommune, rest/TownsOfCommuneController
  updateperson/            UpdatePerson
  persistence/             JdbcClubRepository, JdbcClubCalendar, JdbcPersonRepository, JdbcClubRelationshipRepository and JdbcClubMembers, shared: the clubs, their opening hours, the people, their relationships and the members
  insee/                   InseeCommunes, shared: the INSEE communes reference
  laposte/                 LaPosteDeliveryTowns, shared: the La Poste postcodes
competition/
  domain/                  shared model: Competition, Team, League, Season, ClubId, CompetitionId
  ports/                   shared port: CompetitionRepository
  createcompetition/       CreateCompetition, rest/CreateCompetitionController
  competitionsofseason/    CompetitionsOfSeason, rest/CompetitionsOfSeasonController
  engageteam/              EngageTeam
  persistence/             JdbcCompetitionRepository
accounts/
  domain/                  shared model: Account, AccountId, Username
  ports/                   shared ports: Accounts, PasswordHasher, PasswordGenerator
  createaccount/           CreateAccount, its refusal, cli/CreateAccountCommand
  renewpassword/           RenewPassword, its refusal, cli/RenewPasswordCommand
  signin/                  security/ (AccountSignIns, SignedInAccount), rest/SessionController
  persistence/             JdbcAccounts
  security/                DelegatingPasswordHasher, RandomPasswords
chessmoves/
  domain/                  shared model: Game, Move, Position, ChessRules
  ports/                   shared ports: PgnReader, KeptGames
  replaygame/              ReplayGame, rest/ReplayGameController
  entergame/               EnterGame, rest/EnterGameController
  keepgame/                KeepGame, rest/KeepGameController
  keptgames/               ConsultKeptGames, rest/ConsultKeptGamesController
  deletegame/              DeleteGame, rest/DeleteGameController
  chesslib/                ChesslibPgnReader, ChesslibRules: the only package that knows chesslib
  persistence/             JdbcKeptGames
infrastructure/            Spring Boot application, explicit wiring, transactions, development data
```

The domain model and the ports stay shared: an aggregate has one model, never one per
slice. Unit tests live in the package of what they test; the in-memory fakes live beside
the ports. Acceptance, architecture, contract, end-to-end and infrastructure tests are
cross-cutting. ArchUnit enforces these boundaries (see below).

## Acceptance specifications and Cucumber

Cucumber 7.22.1 runs on the JUnit Platform alongside JUnit Jupiter 6.0.3.
All Cucumber dependencies are test-scoped; the domain has no framework dependencies.

- `src/test/resources/features/implemented` and `features/pending`: despite their names, both hold
  scenarios of delivered features (for example `pending/create_club.feature`) and `implemented` holds
  some specifications outside the build gate. Only the `@acceptance` tag decides what runs.
- `RunCucumberTests`: selects scenarios tagged `@acceptance`; they form the build gate.
- `acceptance/steps`: business-language steps using a scenario driver that calls application use cases.

Scenarios speak only the business language: actors, business actions and outcomes. They never
mention HTTP, URLs, status codes, JSON, SQL, screens, buttons or frameworks; those details
belong to step definitions, drivers and adapters. A scenario must stay true whether it runs
through a use case, the REST API or the user interface (see `AGENTS.md`, section 6).

The build gate covers the delivered slices of the three contexts that have scenarios. Scenarios
about partnerships and external players are bound and pass, but are still tagged `@to_implement`,
so they are outside the gate. Visitor approval and visitor data access remain to be implemented.

A scenario is *pending* when one of its steps is undefined or throws
`PendingException`. CI runs every scenario, outside the build gate, to report pending
and failing ones (see [Continuous integration](#continuous-integration-with-github-actions)).

See [the modeling correction report](docs/club-relationship-refactoring.md) for the
initial inventory, changes and TDD evidence.

## Run the tests

The Maven project targets Java 26 and inherits its dependency management from Spring
Boot 4.1.1, which sets JUnit Jupiter to 6.0.3. Use Eclipse
Temurin 26 (an open-source OpenJDK distribution) and Maven (no Maven wrapper is
currently included). Check that `mvn -version` reports Java 26 before running.

The persistence and end-to-end tests start a real PostgreSQL 18 with Testcontainers,
so a running Docker engine is required (for example OrbStack or Docker Desktop on
macOS; `docker version` must show a Server section). Without it, these tests fail.

```sh
mvn test
```

In IntelliJ, select Temurin 26 as the Project SDK and use the Project SDK for
the Maven importer and runner, then reload the Maven project. The compiler uses
`--release 26` without preview features. Java 26 or newer is required to run the
compiled application.

To run only the affiliation tests:

```sh
mvn -Dtest=affiliation.AffiliationsTests test
```

To run the selected Cucumber scenarios:

```sh
mvn -Dtest=RunCucumberTests test
```

The full `mvn test` command runs the JUnit tests and all selected acceptance
scenarios. Cucumber writes its HTML report to
`target/cucumber/cucumber.html`.

To run every scenario, including pending ones, as CI does (Cucumber exits with a
non-zero status while some scenarios are not passing; the report is still written):

```sh
mvn test-compile org.apache.maven.plugins:maven-dependency-plugin:3.11.0:build-classpath \
  -Dmdep.outputFile=target/test-classpath.txt -Dmdep.includeScope=test
java -cp "target/test-classes:target/classes:$(cat target/test-classpath.txt)" \
  io.cucumber.core.cli.Main --glue acceptance.steps \
  --plugin html:target/cucumber-all/cucumber.html classpath:features
```

Then open `target/cucumber-all/cucumber.html` and filter on `undefined` or `pending`.

In IntelliJ, reload the Maven project after changing `pom.xml`, then run
`RunCucumberTests` to use the same scenario selection as Maven. Editor recognition
of Java step definitions requires Cucumber for Java support in addition to Gherkin.

Use RED → GREEN → REFACTOR for new behavior. Rename and simplify existing code
under green tests, keeping domain language consistent and changes small.

## Code quality with SonarQube and JaCoCo

The build includes SonarScanner for Maven 5.6.0.6792 and JaCoCo 0.8.15.
JaCoCo measures production-code coverage during both JUnit and Cucumber tests.
SonarQube imports that coverage and performs its own static analysis.

Generate the coverage reports locally, without contacting a SonarQube server:

```sh
mvn clean verify
```

- HTML coverage report: `target/site/jacoco/index.html`.
- XML coverage report imported by SonarQube: `target/site/jacoco/jacoco.xml`.
- Cucumber acceptance report: `target/cucumber/cucumber.html`.

`mvn test` runs instrumented tests; `verify` also generates the coverage reports.
Reports remain under the ignored `target` directory. No arbitrary coverage
threshold or analysis exclusion is configured.

### Analysis on SonarQube Cloud

The CI sends the analysis to SonarQube Cloud (organization `sebastien-mace-rbj27yujkbmsfu`, project
`SebMace_chess-manager`, see [ADR 0035](docs/adr/0035-analyser-le-code-avec-sonarqube-cloud.md)).
It covers the back-end and the front-end; coverage is measured on the back-end only.
No quality gate fails the build.

One-time setup, outside the repository:

1. Sign in to <https://sonarcloud.io> with GitHub and import the repository on the free
   plan for public projects. Check the organization and project keys against `pom.xml`.
2. In the project, turn off **Administration → Analysis Method → Automatic Analysis**:
   it cannot run together with the CI analysis.
3. Create an analysis token and save it as the `SONAR_TOKEN` secret in GitHub,
   under **Settings → Secrets and variables → Actions**.

To run an analysis from your machine, export `SONAR_TOKEN` (never commit it, never pass it
as a command-line argument), then:

```sh
mvn clean verify sonar:sonar
```

See the official [Maven scanner documentation](https://docs.sonarsource.com/sonarqube-cloud/advanced-setup/ci-based-analysis/sonarscanner-for-maven)
and [Java coverage documentation](https://docs.sonarsource.com/sonarqube-cloud/enriching/test-coverage/java-test-coverage).

## Mutation testing with PIT

PIT 1.25.9, with its JUnit 5 plugin 1.2.3, checks whether tests detect small
changes to production bytecode. Source files are not rewritten. It mutates every
class in `clubmanagement`, `competition`, `chessmoves` and `accounts` except the `rest` adapters,
`clubmanagement.persistence`, `clubmanagement.insee`, `competition.persistence` and `accounts.persistence`. The `laposte`,
`chesslib` and `chessmoves.persistence` adapters are therefore mutated. It runs every JUnit
`*Tests` class against them, excluding `acceptance` (Cucumber repeats the use-case tests more
slowly), `architecture` (ArchUnit checks dependencies, not behavior), `contract`, `endtoend` and the
tests of the four excluded adapters. The tests of `chessmoves.persistence` are not excluded, although
they start PostgreSQL.

With Maven running on Java 26:

```sh
mvn test-compile org.pitest:pitest-maven:mutationCoverage
```

PIT runs only when explicitly requested; it is not bound to `test` or `verify`.
The first run downloads the plugin and its dependencies from Maven Central.

- HTML report: `target/pit-reports/index.html`.
- XML results: `target/pit-reports/mutations.xml`.
- On macOS: `open target/pit-reports/index.html`.

Reports are ignored by Git, overwritten on the next analysis, and removed by
`mvn clean`. Rerun mutation analysis to regenerate them.

Read each mutation alongside the business rule and the test that detects it:

- `KILLED`: a test failed after the mutation.
- `SURVIVED`: the mutation was exercised but no test detected it; investigate a
  missing example or assertion, or a mutation with equivalent observable behavior.
- `NO_COVERAGE`: no selected test exercised the mutated code.
- Timeouts and execution errors need investigation; they are not passing tests.

No mutation score threshold or value-object exclusion is configured, and the
default mutation operators are used. Surviving and uncovered mutants point to
missing examples or assertions; add tests for the meaningful behavioral gaps.
PIT complements JaCoCo coverage; a perfect score is not proof that every possible
defect is detected.

See the [PIT Maven documentation](https://pitest.org/quickstart/maven/)
and the [JUnit 5 plugin](https://github.com/pitest/pitest-junit5-plugin).

## Architecture tests with ArchUnit

ArchUnit 1.4.2 runs through JUnit Jupiter as a test-only dependency.
`architecture.ArchitectureTests` holds rules over the production classes of the four bounded
contexts (the `..` pattern includes subpackages). In each of `clubmanagement`, `competition`,
`chessmoves` and `accounts`:

- the domain depends on no other part of the context (slices, ports, adapters) nor on
  `infrastructure..`;
- outside the adapters, no class depends on `org.springframework..`, on `infrastructure..` or on an
  adapter. The adapters are the `rest` subpackages and, depending on the context, `persistence`,
  `insee`, `laposte`, `chesslib` and `security`; only `chessmoves.chesslib..` may depend on the chesslib library;
- the slices do not depend on each other; they may all depend on the shared domain and ports.

More rules keep the contexts apart: `clubmanagement`, `competition` and `chessmoves` do not
depend on each other, `accounts` and those three do not depend on each other, and only `accounts`
and `infrastructure` may depend on Spring Security. For `competition` towards `clubmanagement`, this is stricter than ADR 0027: the
rule will have to let the anticorruption adapter through when it is written.

The rules import compiled production classes, excluding test classes, and check
dependencies such as field types, method signatures, annotations and calls.

Run the architecture rules with Maven on Java 26:

```sh
mvn -Dtest=architecture.ArchitectureTests test
```

It also runs automatically with `mvn test` and `mvn verify`. Results appear in
`target/surefire-reports`. Update the adapter package patterns when an adapter is added.

See the [ArchUnit user guide](https://www.archunit.org/userguide/html/000_Index.html).

## Continuous integration with GitHub Actions

The [CI workflow](.github/workflows/ci.yml) runs on pull requests, pushes to `main`
and manual dispatches. Its `Tests and mutation analysis` job uses Ubuntu 24.04,
Eclipse Temurin Java 26 and Maven, with a cache of Maven dependencies.

The job runs these steps in order:

1. The unit tests of the report script (`.github/scripts/test_ci_report.py`).
2. `mvn clean verify`: compiles and packages the project, runs JUnit (including
   ArchUnit) and the Cucumber build gate selected by `RunCucumberTests`, and creates
   the JaCoCo reports.
3. A report-only Cucumber run of every scenario, through Cucumber's command-line
   runner. Pending or failing scenarios do not fail this step; a missing report does.
4. PIT on the scope configured in `pom.xml`.
5. `.github/scripts/ci_report.py`, which writes the run summary and assembles the
   report site.
6. The SonarQube Cloud analysis, after the report uploads. It is skipped for pull
   requests from forks, which receive no secret.

A `Deployed application` job runs `deploy/guards-test.sh` then `deploy/check.sh`: it builds the
images, starts them from an empty database and checks that nothing opens without a password and a
sign-in. It then
runs `deploy/backup-test.sh` and `deploy/install-test.sh`.

A separate `Front-end tests and build` job uses Node.js 26 with a cache of npm
dependencies. In `front-end/`, it installs the dependencies from the lockfile
(`npm ci`), runs the component tests and builds the application. A failing test or
build error fails this job.

A compilation failure, failing test, architecture violation, failing build-gate
scenario or PIT execution error fails the back-end job. As in local development, no JaCoCo or
mutation-score threshold is enforced: a surviving mutant alone does not fail the job.

Reports are available in three places:

- **Run summary**: on the run page, a table of test counts, coverage and mutation
  score, followed by the pending scenarios with links to their source lines.
- **GitHub Pages**: <https://sebmace.github.io/chess-manager/> publishes the same
  summary with the JaCoCo, PIT and Cucumber HTML reports. The Cucumber report covers
  every scenario; filter it on `undefined` or `pending`. The site is updated by the
  `Publish reports to GitHub Pages` job after each successful push to `main`, and is
  public. Pages must use **Settings → Pages → Source: GitHub Actions**.
- **Artifact**: **Actions → CI → the run → Artifacts → test-reports** contains the
  raw Surefire results and both Cucumber reports. It is uploaded even after a failure
  and retained for 14 days; reports from steps that did not complete may be absent.

The only project secret is `SONAR_TOKEN`, used by the analysis step. Only the
publishing job receives the `pages: write` and `id-token: write` permissions.
Actions are pinned to commit hashes, with their release versions in comments; the
Maven dependency plugin used by step 3 is pinned by version. A newer run on the same
Git ref cancels an older in-progress run.

After the first successful GitHub run, the repository's branch rules can require
the `Tests and mutation analysis` status check before merging into `main`.
Adding this workflow does not itself enable that repository setting.

## License and authorship

MIT License. Created by Sébastien Macé. The licence stays MIT as long as no GPL or AGPL dependency
is integrated (ADR [0038](docs/adr/0038-un-mvp-des-parties-montrable-et-deployable.md)).
Human contributors remain responsible for reviewing and understanding their contributions.
