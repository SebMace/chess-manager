# État des lieux de Chess Manager

Au 29 décembre 2026. Décrit `main`.

## En une minute

- Une application web autour des échecs : un back-end Java, un front-end Angular, une base
  PostgreSQL.
- La priorité est aux parties : on les rejoue depuis leur PGN, on les saisit coup par coup, on les
  conserve, on les consulte et on les supprime (ADR 0032).
- La gestion de club fonctionne en grande partie. Les compétitions sont commencées. Aucune nouvelle
  slice n'y est planifiée.

## Ce que l'on peut faire à l'écran

| Adresse (`http://localhost:4200`) | Ce qu'on y fait |
|---|---|
| `/` | voir les clubs d'un comité |
| `/clubs/new` | créer un club, avec aide à la saisie de l'adresse |
| `/clubs/<id>/opening-hours` | définir les horaires d'ouverture |
| `/clubs/<id>/members` | inscrire un membre et voir les membres |
| `/competitions` | voir les compétitions de la saison |
| `/competitions/new` | créer une compétition |
| `/games/replay` | rejouer une partie depuis son PGN |
| `/games/enter` | saisir une partie et la conserver |
| `/games` | voir les parties conservées, en supprimer |
| `/games/consult` | consulter une partie conservée |

Existent dans le code, sans écran : engager une équipe ; enregistrer et modifier une personne, un
prospect, une licence, un partenariat ; reconnaître un joueur externe.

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
zéro : huit clubs fictifs de dix joueurs et la Nationale 4. Les parties conservées restent.

## Comment le code est rangé

| Dossier | Contenu |
|---|---|
| `src/main/java/clubmanagement` | clubs, personnes, licences, horaires, communes, codes postaux |
| `src/main/java/competition` | compétitions et équipes engagées |
| `src/main/java/chessmoves` | coups, déroulement et conservation des parties |
| `src/main/java/infrastructure` | démarrage, câblage Spring, données de démonstration |
| `src/main/resources/db/migration` | schéma de la base (Flyway, V1 à V17) |
| `front-end/` | écrans Angular |
| `front-end/pacts/` | contrat entre le front et le back |
| `docs/adr/` | décisions d'architecture |
| `docs/slices.md` | ce qui est fait et ce qui reste |

Le domaine ne dépend ni de Spring ni de la base, et les trois contextes ne dépendent pas les uns des
autres ; ArchUnit le vérifie.

## Travail hors de `main`

| Quoi | Où | État |
|---|---|---|
| Recentrage sur la vie des clubs (ADR 0030, licence AGPL 0031) | PR 31 | ouverte, en conflit avec `main` |
| Rencontres, calendrier, résultats | branche `feat/create-competition` | poussée, sans PR |
| Confronter des coups candidats (Chess Decision, ADR 0026) | branche `feat/confront-candidate-moves` | documents seulement, sans PR |

## La suite

Les prochaines slices portent sur les parties ; elles se choisissent dans `docs/slices.md`. La dictée
et la photo de la feuille de partie viendront peut-être plus tard.
