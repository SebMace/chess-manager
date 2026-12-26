# État des lieux de Chess Manager

Au 26 décembre 2026. Décrit `main`, avec la première slice des parties d'échecs.

## En une minute

- Une application web pour la vie d'un club d'échecs : un back-end Java, un front-end Angular, une
  base PostgreSQL.
- La gestion de club fonctionne en grande partie. Les compétitions sont commencées.
- On peut rejouer une partie d'échecs sur un échiquier à partir de son PGN, et en saisir une coup par
  coup (sans la conserver).

## Ce que l'on peut faire à l'écran

| Adresse (`http://localhost:4200`) | Ce qu'on y fait |
|---|---|
| `/` | voir les clubs d'un comité |
| `/clubs/new` | créer un club, avec aide à la saisie de l'adresse |
| `/clubs/<id>/opening-hours` | définir les horaires d'ouverture |
| `/clubs/<id>/members` | inscrire un membre et voir les membres |
| `/competitions` | voir les compétitions de la saison |
| `/competitions/new` | créer une compétition |
| `/games/replay` | rejouer une partie |
| `/games/enter` | saisir une partie |

Existent dans le code, sans écran : enregistrer et modifier une personne, un prospect, une licence,
un partenariat ; reconnaître un joueur externe.

## Lancer l'application

Il faut Java 26, Maven et Docker (OrbStack) démarré.

```bash
mvn spring-boot:run
```

Puis, dans un second terminal :

```bash
cd front-end && npm start
```

Ouvrir <http://localhost:4200>. À chaque démarrage, les données de démonstration sont remises à
zéro : huit clubs fictifs de dix joueurs.

## Comment le code est rangé

| Dossier | Contenu |
|---|---|
| `src/main/java/clubmanagement` | clubs, personnes, licences, horaires, communes |
| `src/main/java/competition` | compétitions |
| `src/main/java/chessmoves` | coups et déroulement d'une partie |
| `src/main/java/infrastructure` | démarrage, câblage Spring, données de démonstration |
| `src/main/resources/db/migration` | schéma de la base (Flyway, V1 à V15) |
| `front-end/` | écrans Angular |
| `front-end/pacts/` | contrat entre le front et le back |
| `docs/adr/` | décisions d'architecture |
| `docs/slices.md` | ce qui est fait et ce qui reste |

Dans chaque contexte : `domain` porte les règles, un dossier par cas d'usage (par exemple
`createclub`, avec son REST), `ports` les interfaces, puis les adaptateurs (`persistence`, `insee`,
`laposte`). Le domaine ne dépend ni de Spring ni de la base ; ArchUnit le vérifie.

## Travail non terminé

| Quoi | Où | État |
|---|---|---|
| Recentrage sur la vie des clubs (ADR 0030, licence AGPL 0031) | PR 31 | ouverte, non fusionnée |
| Engager une équipe | PR 30 | ouverte |
| Confronter des coups candidats (Chess Decision) | branche `feat/confront-candidate-moves` | documents seulement, non poussée |
| Alignement des documents sur les compétitions | branche `docs/align-competition-records` | un commit, sans PR |

## La partie « échecs »

- `Game` : une position de départ et les coups joués. Un coup n'est ajouté que s'il est légal.
- `ReplayGame` : lit un PGN et donne la position après chaque coup. Rien n'est conservé.
- `EnterGame` : écrit le coup joué sur l'échiquier après ceux déjà saisis. Rien n'est conservé.
- La bibliothèque `chesslib` fait les règles, derrière un adaptateur.
- L'échiquier à l'écran est `cm-chessboard` (ADR 0033).

## La priorité

Décidé le 26 décembre 2026 (ADR 0032) : lire
et écrire des parties sur un échiquier.

1. Rejouer une partie à partir de son PGN (fait).
2. Saisir une partie coup par coup (fait).
3. Conserver une partie.
4. Plus tard : dicter, puis photographier la feuille de partie.
