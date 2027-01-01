# Glossaire : le langage ubiquitaire

Un terme par concept, dans un contexte donné. Le code fait foi ; ce glossaire le décrit au
1er janvier 2027 et signale les écarts. **Aucun renommage n'est fait ici** : un écart se corrige dans
la slice qui touche le terme.

« À confirmer » : question pour le Product Owner, rassemblées en fin de page.

## Chess Moves

| Term | Sens | Règles | Dans le code |
|---|---|---|---|
| Game | une partie : position de départ et coups joués depuis | un coup n'est ajouté que si les règles l'acceptent | `Game` |
| Position | la disposition des pièces, le trait, les droits restants, en FEN | | `Position` |
| Move | le coup d'un seul camp, en notation algébrique (SAN). Le code appelle « move » un **demi-coup** | le premier demi-coup est le numéro 1 | `Move`, `Variation.insteadOfMove` |
| Played move | un coup avec la position qu'il a produite | | `PlayedMove` |
| Board move | le geste sur l'échiquier : case de départ, d'arrivée, promotion | une promotion se choisit | `BoardMove` |
| Variation | la ligne proposée à la place d'un coup joué | pas sur une partie en cours ; différente du coup joué ; une par demi-coup | `Variation`, `ProposedVariations` |
| Players | les noms des Blancs et des Noirs tels que notés | nom vide = inconnu (`?`) | `Players` |
| Game result | l'issue, comme un PGN l'écrit | un mat décide le résultat | `GameResult` |
| PGN / FEN / SAN | formats standard de partie, de position, de coup | une FEN n'est pas un historique | `Pgn`, `PgnReader` |
| Kept game | une partie conservée, identifiée et gardée en PGN | une partie terminée n'est pas réécrite | `KeptGame`, `StoredGame`, `ListedGame`, `KeptGames` |
| Owner | l'utilisateur qui a conservé la partie | **à venir** (ADR 0047) | `OwnerId` |

**Écarts.** « Kept », « Stored » et « Recorded » sont proches : *kept* est le terme métier ;
`StoredGame` est la forme relue par le port ; `RecordedGame` est la partie lue d'un PGN, pas encore
vérifiée. Le front-end écrit `chess-moves`, le back-end `chessmoves`. `GameResult.UNKNOWN` sert aussi
de « partie en cours ».

## Club Management

| Term | Sens | Règles | Dans le code |
|---|---|---|---|
| Club | une association d'échecs | commune, siège et salle de jeu obligatoires ; identifiant FFE unique | `Club`, `ClubId`, `FfeClubId` |
| Managed club | un club qui utilise l'application | absolu, indépendant de tout joueur | `Club.managedByApplication` |
| Committee | le comité départemental de la FFE | le club est dans son département | `CommitteeCode` |
| Commune | une commune du code officiel géographique | | `Commune`, `CommuneCode` |
| Person | une personne connue d'un club, licenciée ou non | | `Person`, `PersonId` |
| Licensed player | une personne qui a une licence FFE | garde à vie son identifiant FFE | `FfeId`, `FfeLicenseType` (A, B) |
| Club relationship | le lien d'une personne avec un club | une par couple personne et club | `ClubRelationship`, `RelationshipStatus` |
| Prospect | intéressé, sans licence cette saison | | `PROSPECT` |
| Member | licencié dans ce club pour la saison | un seul club par saison | `MEMBER`, `ClubMembers` |
| Partner | autorisé par le club sans en être membre | | `PARTNER` |
| External player | un joueur affilié à un autre club, relatif à un club donné | à ne pas confondre avec « club non géré » | `isexternalplayer` |
| Visitor | un invité autorisé à consulter des données | scénarios en attente, rien dans le code | `features/pending` |
| Season | la saison sportive, datée par ses deux années | | `Season` |
| Session | un créneau d'ouverture hebdomadaire | | `Session`, `Venue`, `Activity` |
| Elo rating | le classement | jamais négatif ; absent n'est pas zéro | `EloRating` |
| FIDE title | titre à vie | | `FideTitle`, `FideId` |

**Écarts.** `FideTitle` mélange l'anglais (`CM`) et les sigles français (`MF`, `MI`, `GMI`, soit FM,
IM, GM). « Rating » et « Elo » alternent (`rating` au front, `elo` dans le contrat).
`giveEloRating` et `recordEloRating` font presque la même chose, et le premier est un setter.
**« Session » désigne un créneau du club : la session de connexion s'appellera toujours
« login session »** dans les noms et les documents.

## Team Competition

| Term | Sens | Règles | Dans le code |
|---|---|---|---|
| Competition | une compétition par équipes d'une saison | au moins un échiquier | `Competition` |
| Organizing league | la Ligue qui l'organise | | `League` |
| Team | une équipe engagée par un club, numérotée | numéro = rang d'engagement du club | `Team` |
| Boards | le nombre d'échiquiers d'une rencontre | | `Competition.boards` |
| Match, round, lineup, result | rencontre, ronde, composition, résultat | commencés sur la branche `feat/create-competition`, absents de `main` | aucun |

**Écarts.** `ClubId` et `Season` existent aussi dans Club Management : duplication voulue. Pour un
match par équipes, « Match » est la rencontre et « Game » la partie d'un échiquier.

## Comptes (proposé, ADR 0047)

| Term | Sens |
|---|---|
| User account | de quoi se connecter : identifiant de connexion, mot de passe haché, identifiant stable |
| User | la personne qui se connecte |
| Login session | la connexion ouverte côté serveur |
| Player | le nom d'un camp dans une partie ; **jamais** un compte |

Sébastien peut posséder une partie entre Botvinnik et un autre joueur : le propriétaire n'est aucun
des deux.

## À confirmer

Sans urgence, à poser quand la slice concernée démarre.

1. Un PGN au résultat inconnu est-il une partie terminée ou en cours ? (avant l'import)
2. Les titres FIDE s'affichent-ils en sigles français ou internationaux ?
3. « Partner » et « Visitor » sont-ils encore deux notions utiles ?
4. Entre « Elo » et « Rating », quel terme garder ?
