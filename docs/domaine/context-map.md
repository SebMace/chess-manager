# Context map de Chess Manager

Établie le 1er janvier 2027 sur `main` (commit `a42c799`). Elle distingue ce qui **existe** de ce qui
est **visé**. Le vocabulaire est dans le [glossaire](glossaire.md), les décisions dans les
[ADR](../adr/README.md).

Un bounded context est ici un package Java et un dossier Angular d'un même monolithe
([ADR 0002](../adr/0002-monolithe-modulaire.md)), jamais un service à part.

## Les contextes

| Contexte envisagé | Verdict | Dans le code |
|---|---|---|
| Chess Moves | **confirmé**, livré | `chessmoves`, `chess-moves/` |
| Club Management | **confirmé**, livré en partie | `clubmanagement`, `club-management/` |
| Team Competition | **confirmé**, commencé | `competition`, `competition/` |
| Game Management | pas un contexte : conserver, lister, supprimer une partie est déjà dans Chess Moves | `chessmoves.keepgame`, `keptgames`, `deletegame` |
| Identity & Access | module générique `accounts` proposé (ADR 0047, pas encore acceptée), pas un contexte métier | rien |
| Player Directory | à ne pas créer maintenant, voir plus bas | `Person` (club), `Players` (deux noms d'une partie) |
| Calendar | Craft Calendar, décidé ([ADR 0016](../adr/0016-craft-calendar-contexte-generique.md)), non extrait | port `ClubCalendar`, `Session` |
| Chess Training | rien : Chess Decision est en pause | rien |

## Aujourd'hui

```mermaid
flowchart LR
    UI[Front-end Angular] -- HTTP, contrat Pact --> CM[Club Management]
    UI -- HTTP, contrat Pact --> CO[Team Competition]
    UI -- HTTP, contrat Pact --> MV[Chess Moves]
    CM -. identifiant de club, recopié .-> CO
    INSEE[(COG INSEE)] --> CM
    POSTE[(Base La Poste)] --> CM
    CL[[chesslib]] --> MV
```

| Relation | Forme réelle |
|---|---|
| Club Management → Team Competition | `competition.domain.ClubId` reçoit un UUID. Aucun port, aucune vérification que le club existe, aucune clé étrangère. Seules les données de développement (`infrastructure.DevelopmentData`) font le lien. |
| Chess Moves ↔ les deux autres | aucune |
| Chess Moves → `chesslib` | couche anticorruption `chessmoves.chesslib` |
| Club Management → INSEE, La Poste | adaptateurs `clubmanagement.insee` et `clubmanagement.laposte` |
| Back-end ↔ front-end | contrat `front-end/pacts/`, vérifié par `contract.FrontEndContractTests` |

Événements métier dans le code : **aucun**. Aucun cas d'usage n'en demande.

## Cible

```mermaid
flowchart LR
    AC[accounts, générique] -- identité de la session --> REST[Adaptateur REST de Chess Moves]
    REST -- OwnerId --> MV[Chess Moves]
    CM[Club Management, amont] -- port de lecture + ACL --> CO[Team Competition, aval]
    CM -- port ClubCalendar --> CAL[Craft Calendar]
    CO -- rondes, plus tard --> CAL
```

| Intégration | Contrat | Quand |
|---|---|---|
| `accounts` → Chess Moves | le `java.security.Principal` de la session, traduit en `OwnerId` par l'adaptateur REST. Aucun import entre les deux. | première slice d'authentification (ADR 0047) |
| Club Management → Team Competition | port côté `competition`, adaptateur anticorruption seul à lire `clubmanagement` ([ADR 0027](../adr/0027-competition-contexte-distinct.md)). La règle ArchUnit actuelle, qui interdit tout, devra alors être assouplie pour lui seul. | quand un cas d'usage doit lire un club |
| Team Competition → Craft Calendar | à décider (les ADR 0016 et 0027 ne relient pas encore les rondes au calendrier) | à la demande |

## Dépendances interdites

| Interdit | Vérifié par `ArchitectureTests` |
|---|---|
| Domaine → cas d'usage, ports, adaptateurs, Spring | oui |
| Une slice → une autre slice | oui |
| Chess Moves ↔ Club Management, Chess Moves ↔ Team Competition | oui |
| Club Management → Team Competition | oui |
| Team Competition → Club Management | oui (totalement, faute d'anticorruption) |
| Hors `chessmoves.chesslib` → `chesslib` | oui pour `chessmoves` seulement |
| `accounts` ↔ contextes métier ; Spring Security hors `accounts` et `infrastructure` | à ajouter avec `accounts` |
| Règle d'échecs dans le front-end ([ADR 0009](../adr/0009-front-end-angular-separe.md)) | non, relecture |

## Player Directory : pas maintenant

Aujourd'hui un joueur d'une partie est un **nom libre** (`Players`), et un joueur de club est une
`Person` de Club Management. Aucun cas d'usage ne relie les deux : un référentiel serait vide et
obligerait à saisir avant d'importer.

Le créer se justifiera quand un cas d'usage demandera de reconnaître le même joueur d'une partie à
l'autre (recherche par joueur, homonymes, identifiant FIDE). Il devra alors :

- rester facultatif : une partie s'importe avec un nom inconnu ou vide ;
- ne pas classer les joueurs en catégories exclusives (historique, professionnel, affilié FIDE ou
  FFE, de club) : ce sont des faits qui se cumulent ;
- être relié par identifiant, sans partager son modèle.

## Zones ambiguës

| Zone | Problème | Quand trancher |
|---|---|---|
| `Person` | porte à la fois l'identité d'un joueur (FIDE, titre, Elo) et des données de club (courriel, licence) | avec Player Directory |
| `Team.club` | rien ne garantit que le club existe | avec l'anticorruption |
| `Season` | deux records identiques, un par contexte : duplication voulue, mais aucun des deux ne refuse des années incohérentes | au premier besoin |
| Résultat `*` | signifie à la fois « inconnu » et « partie en cours » : une partie historique au résultat inconnu serait traitée comme inachevée | avant *Keep a game from its PGN* |
| `infrastructure.DevelopmentData` | seul endroit qui relie club et compétition | acceptable en développement |
| `ClubCalendar` | les horaires sont gérés par Club Management en attendant Craft Calendar | à l'extraction |
