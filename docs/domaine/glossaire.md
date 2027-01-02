# Glossaire : le langage ubiquitaire

Un terme par concept, dans un contexte donné. Le code et les scénarios utilisent le terme anglais ;
les écrans et les échanges avec le Product Owner, le terme français. **Aucun renommage n'est fait
ici** : un écart se corrige dans la slice qui touche le terme.

Colonne « État » : **code** (présent sur `main`), **décidé** (règle du Product
Owner, pas codée), **à confirmer**.

- [Chess Moves](#chess-moves)
- [Player Directory](#player-directory)
- [Accounts](#accounts)
- [Club Management](#club-management)
- [Team Competition](#team-competition)
- [Calendar](#calendar)
- [Mots qui changent de sens](#mots-qui-changent-de-sens)

## Chess Moves

### La partie et son déroulement

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Game | partie | une position de départ et les coups joués depuis ; elle n'accepte un coup que si les règles le permettent | `Game` | code |
| Starting position | position de départ | la position standard, ou une autre donnée par le PGN. Notre écriture n'écrit pas encore `SetUp` ni `FEN` | `Game.startingPosition` | code |
| Position | position | pièces, trait, droits de roque, prise en passant et compteurs, en FEN. Une position n'est pas un historique | `Position` | code |
| Side to move | trait | le camp qui doit jouer | `Position.whiteToMove` | code |
| Side | camp | Blancs (White) ou Noirs (Black) | aucun type | code |
| Ply / half-move | demi-coup | le coup d'un seul camp ; le premier est le numéro 1 | nommé `Move` | code |
| Move number | numéro de coup | un coup complet réunit un coup blanc et sa réponse : `2.` ou `2...` | `Position.numbered` | code |
| Move | coup | dans le code, **un demi-coup** écrit en SAN (`Cf3` s'écrit `Nf3`) | `Move` | code |
| Played move | coup joué | un coup et la position qu'il a produite | `PlayedMove` | code |
| Main line | ligne principale | les coups réellement joués ; aucune annotation ne les change | `Game.playedMoves` | code |

### Saisir

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Enter a game | saisir | entrer les coups un à un, sur l'échiquier, d'un seul tenant et sans variante | `EnterGame` | code |
| Board move | geste sur l'échiquier | case de départ, case d'arrivée, promotion | `BoardMove` | code |
| Promotion | promotion | la pièce que devient un pion ; le joueur la choisit | `BoardMove.Promotion` | code |
| Illegal move | coup illégal | refusé, jamais écrit | `IllegalMove`, `IllegalBoardMove` | code |
| Ambiguous destination | case ambiguë | plusieurs pièces peuvent y aller : le joueur désigne la pièce | `SeveralPiecesReach` | code |
| Take back | annuler le dernier coup | efface le dernier coup d'une partie non conservée | écran | non commité |
| Truncate | effacer les coups suivants | efface ce qui suit le coup affiché, après accord | écran | non commité |

### Conserver

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Keep | conserver | écrire la partie en base, en PGN. Les coups sont revérifiés | `KeepGame.keep` | code |
| Kept game | partie conservée | une partie identifiée (`GameId`), gardée en PGN | `KeptGame`, `KeptGames` | code |
| Save for later | sauvegarder provisoirement | conserver une partie non finie pour la reprendre | `KeepGame.keepAgain` | code |
| Finished game | partie terminée | saisie entière : elle a un résultat ; ses coups ne changent plus | `GameAlreadyOver`, `GameStillInProgress` | code |
| Imported game | partie importée | écrite ailleurs ; son PGN d'origine est gardé tel quel, jamais réécrit | aucun | décidé, avec l'import de plusieurs parties |
| Delete | supprimer | retirer la partie ; le refaire ne change rien | `DeleteGame` | code |

### Écrire une partie

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| PGN | PGN | le texte d'une partie : étiquettes puis coups. **Lire avec tolérance, écrire strictement** | `Pgn`, `PgnReader` | code |
| Tag | étiquette | `Event`, `Site`, `Date`, `Round`, `White`, `Black`, `Result` ; inconnue : `?` | `Game.pgn` | code |
| Movetext | suite des coups | les coups numérotés, terminés par le résultat | `Game.movetext` | code |
| Original PGN | PGN d'origine | le texte importé, immuable | aucun | décidé |
| SAN | notation algébrique | `Nf3`, `O-O`, `exd5`, `a8=Q`, `+` échec, `#` mat | `Move.san` | code |
| FEN | FEN | le texte d'une position | `Position.fen` | code |
| Result | résultat | `1-0`, `0-1`, `1/2-1/2`, ou `*`. Un mat l'emporte sur le résultat annoncé | `GameResult` | code |

### Annoter

Règles du Product Owner : **seule une partie terminée s'annote**, par **un seul commentateur, son
propriétaire**. La ligne principale ne change pas.

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Annotate | annoter | ajouter variantes, commentaires, jugements et évaluations à une partie terminée | | décidé |
| Commentator | commentateur | le propriétaire de la partie | aucun | décidé |
| Variation | variante | la ligne proposée à la place d'un demi-coup ; son premier coup diffère du coup joué ; une seule par demi-coup ; une ligne vide la retire. Sur une partie terminée et conservée, jouer un autre coup légal que celui de la partie l'introduit, après accord du joueur | `Variation`, `AddVariation` | code |
| Sub-variation | sous-variante | une variante dans une variante ; ignorée à la lecture aujourd'hui | aucun | à confirmer |
| Move of a variation | coup d'une variante | désigné par le demi-coup que la variante remplace et par son rang dans la variante, à partir de 1 | `VariationStep` | code |
| Annotations | annotations | les jugements et commentaires des coups d'une même suite, la partie ou une variante ; quand une variante change, ceux des coups qui restent sont gardés | `Annotations` | code |
| Comment | commentaire | un texte libre sur un demi-coup de la partie ou d'une variante | `CommentMove` | code |
| Judgement | jugement d'un coup | très bon `!!`, bon `!`, intéressant `!?`, douteux `?!`, mauvais `?`, très mauvais `??` | `MoveJudgement` | code |
| Evaluation | évaluation de la position | qui est mieux après un coup de la partie : égalité, position peu claire, avantage léger, net ou décisif des Blancs ou des Noirs ; une seule par position ; distincte du jugement du coup, qui peut l'accompagner | `PositionEvaluation`, `EvaluatePosition` | code |

### Rejouer et chercher

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Replay | rejouer | suivre une partie coup par coup depuis son PGN ; s'arrête au premier coup illégal | `ReplayGame` | code |
| Navigate | avancer, reculer | changer le coup affiché sans changer la partie | écran | code |
| Flip the board | retourner l'échiquier | montrer le camp des Noirs en bas | écran | code |
| Position search | recherche de position | retrouver les parties passées par une position : pièces, trait, roques et prise en passant légale, sans les compteurs | `PositionKey` proposé | décidé, plus tard |

### Les personnes autour d'une partie

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Owner | propriétaire | l'utilisateur qui a conservé la partie ; seul à la voir et à la changer | `OwnerId` | code |
| Players of a game | joueurs d'une partie | deux noms libres, un par camp ; vide = inconnu | `Players` | code |
| Last name, first name | nom, prénom | facultatifs pour chaque camp ; le PGN les écrit « Nom, Prénom » | aucun | décidé |
| Elo of a player in a game | classement Elo | facultatif ; celui du jour de la partie (`WhiteElo`, `BlackElo`), jamais perdu quand le PGN est réécrit | aucun | décidé |
| Unnamed player | joueur non nommé | choisi par « Ne pas nommer ce joueur », par respect de sa vie privée : le PGN écrit `NN`, sans prénom ni Elo. Distinct d'un joueur inconnu (`?`) | aucun | décidé |
| End of game | fin de partie | mat, ou fin déclarée par le joueur ; un écran à part demande joueurs et résultat, et permet de revenir à la partie | écran | décidé |
| Player link | désignation | le rattachement facultatif d'un camp à un `Player` du référentiel | aucun | décidé ; qui le fait : à confirmer |
| Visibility | visibilité | `private`, `protected` ou `public` | aucun | décidé |
| Private | privée | visible du propriétaire seul | | décidé |
| Protected | protégée | visible aussi des membres du club **du propriétaire** | | décidé |
| Public | publique | visible de **tout utilisateur connecté**, jamais sans compte | | décidé |

Quelle que soit la visibilité, **seul le propriétaire modifie, annote et supprime**.

### Écarts à corriger

- Le même geste porte trois noms : « conserver » (bouton), « enregistrées » (titre de la liste),
  « sauvegardée provisoirement ». Terme proposé : **conserver**.
- `Move` désigne un demi-coup.
- `KeptGame`, `StoredGame` (relue par le port), `ListedGame` (dans la liste), `RecordedGame` (lue d'un
  PGN, non vérifiée), `ReplayedGame` (rejouée) : cinq formes pour une partie. *Kept* est le terme
  métier ; les autres restent des formes techniques.
- `GameResult.UNKNOWN` signifie aussi « partie en cours ». Une partie importée sans résultat n'est
  pas en cours de saisie : il faudra distinguer les deux.
- Dossier `chess-moves` au front-end, package `chessmoves` au back-end.

## Player Directory

Décidé le 1er janvier 2027 : **un joueur existe sans club**. Le contexte n'a pas encore de code.

| Term | Français | Définition et règles | État |
|---|---|---|---|
| Player | joueur | une personne qui joue ou a joué aux échecs ; historique, professionnel, de club ou inconnu du monde | décidé |
| Player name | nom du joueur | un affichage, jamais une identité : il y a des homonymes | décidé |
| FIDE ID | identifiant FIDE | attribué une fois, jamais remplacé | règle codée dans `Person` |
| FFE ID | identifiant FFE | reçu à la première licence, gardé à vie | règle codée dans `Person` |
| FIDE title | titre FIDE | acquis à vie | `FideTitle`, dans Club Management |
| Rating | classement Elo | change dans le temps ; absent n'est pas zéro | `EloRating`, dans Club Management |
| Affiliated | affilié | à la FIDE, à la FFE, à aucune : des faits qui se cumulent, pas des catégories | décidé |

Ne sont **pas** un joueur : le compte, le propriétaire, la personne prospect qui ne joue pas.

## Accounts

| Term | Français | Définition et règles | État |
|---|---|---|---|
| User | utilisateur | la personne qui se connecte | décidé |
| User account | compte | nom d'utilisateur, mot de passe haché, identifiant stable ; créé à la main ; `Account` dans le code | code |
| Username | nom d'utilisateur | sert à se connecter ; n'est pas le nom du joueur ; lettres sans accent, chiffres, « . », « _ », « - », sans égard aux majuscules ; unique | code ; pseudonyme pour l'instant |
| Player claim | « je suis ce joueur » | l'utilisateur désigne son joueur ; sans effet tant qu'il n'est pas validé | décidé (ADR 0048) |
| Claim validation | validation | l'administrateur de l'application, et lui seul, valide ou refuse | décidé |
| Linked player | joueur du compte | au plus un joueur par compte, un compte par joueur | à confirmer |
| Administrator | administrateur de l'application | crée les comptes, valide les désignations | décidé |
| Login session | session de connexion | la connexion ouverte côté serveur | proposé |

## Club Management

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Club | club | association avec une commune, un siège, une salle de jeu | `Club` | code |
| FFE club ID | identifiant FFE du club | unique | `FfeClubId` | code |
| Managed club | club géré par l'application | propriété du club seul, quel que soit le joueur | `managedByApplication` | code |
| External club | club extérieur | relatif à un joueur et une saison : ni affilié, ni prospect, ni partenaire | aucun | décidé |
| Active club | club actif | le club de l'utilisateur connecté | aucun | décidé |
| Committee, League | comité départemental, ligue | le club est dans le département de son comité | `CommitteeCode` | code |
| Person | personne | une personne connue d'un club, licenciée ou non | `Person` | code |
| License | licence A ou B | une par saison ; la première donne l'identifiant FFE | `FfeLicenseType` | code |
| Affiliation | affiliation | la licence d'une personne dans un club pour une saison ; un seul club par saison, sans reconduction tacite | `ClubAffiliations` | code |
| Relationship | relation | le lien d'une personne avec un club | `ClubRelationship` | code |
| Prospect | prospect | non licencié, intéressé | `PROSPECT` | code |
| Member | membre | licencié dans ce club pour la saison ; il faut être licencié | `MEMBER` | code |
| Partner | partenaire | lié au club sans y être affilié, à sa demande | `PARTNER` | code |
| External player | joueur extérieur | affilié à un club non géré | `IsExternalPlayer` | code |
| Visitor | visiteur | prospect ou partenaire approuvé par le président | aucun | scénarios en attente |
| President | président | approuve visiteurs et partenaires ; doit être membre | aucun | décidé |
| Secretary, Treasurer | secrétaire, trésorier | dirigeants du club | aucun | décidé |
| Season | saison | datée par ses deux années | `Season` | code |
| Registered office | siège social | adresse officielle | `PostalAddress` | code |
| Playing venue | salle de jeu | lieu des séances ; une séance « à la salle » la suit si le club déménage | `Venue` | code |
| Opening hours | horaires d'ouverture | l'ensemble des séances, défini d'un coup | `DefineOpeningHours` | code |
| Session | séance | un créneau hebdomadaire, avec une activité facultative | `Session`, `Activity` | code |
| Commune, Postcode, Delivery town | commune, code postal, ville de distribution | un code postal ne se déduit pas d'une commune : on propose | `Commune`, `Postcode`, `DeliveryTown` | code |

**Écarts.** `FideTitle` mélange `CM` et les sigles français `MF`, `MI`, `GMI`. « Rating » et « Elo »
alternent. `giveEloRating` est un setter, proche de `recordEloRating`. « External player » veut dire
« affilié à un club non géré » dans un scénario, alors que « external club » est relatif à un joueur.

## Team Competition

| Term | Français | Définition et règles | Code | État |
|---|---|---|---|---|
| Competition | compétition | par équipes, pour une saison | `Competition` | code |
| Organizing league | ligue organisatrice | | `League` | code |
| Boards | nombre d'échiquiers | au moins un | `Competition.boards` | code |
| Team | équipe engagée | une équipe d'un club, numérotée par rang d'engagement | `Team` | code |
| Engage | engager une équipe | | `EngageTeam` | code |
| Round | ronde | une journée de la compétition | branche non fusionnée | à relire dans le règlement |
| Match | rencontre | deux équipes, une ronde | branche non fusionnée | idem |
| Board | échiquier | la place d'une partie dans une rencontre | branche non fusionnée | idem |
| Lineup | composition | les joueurs alignés, échiquier par échiquier | aucun | idem |
| Match sheet | feuille de match | la composition et les résultats signés | aucun | idem |
| Game to file | partie « à classer » | partie de compétition dont la ronde est inconnue | aucun | à confirmer |

## Calendar

Pas encore un contexte. Termes prévus par l'ADR 0016 : calendar, event, recurrence. La « Session » du
club en est la première utilisation. Rien n'est nommé avant l'extraction.

## Mots qui changent de sens

| Mot | Sens à ne pas confondre |
|---|---|
| Joueur | `Player` (référentiel), les deux noms d'une partie (`Players`), un licencié d'un club |
| Personne, utilisateur, joueur, membre | `Person` : connue d'un club. `User` : se connecte. `Player` : joue. `Member` : licencié ici cette saison. Une même personne peut être les quatre |
| Club « géré », « extérieur », « actif » | propriété du club ; relatif à un joueur ; celui de l'utilisateur |
| Session | séance du club ; session de connexion |
| Match, Game | rencontre entre équipes ; partie d'un échiquier |
| Conserver, enregistrer, sauvegarder | un seul sens visé : conserver. « Sauvegarde » désigne la copie de la base |
| Coup | coup complet (numéroté) ; demi-coup (`Move`) |
| Annotation, analyse | annotation : celle du propriétaire. « Analyse » : à ne plus employer tant qu'il n'y a qu'un commentateur |
