# 29. ChessMoves, un bounded context pour les coups et le déroulement d'une partie

Date : 2026-10-23

## Statut

Acceptée

## Contexte

Le porteur du projet veut rejouer une partie à partir de son PGN, et plus tard en saisir une : une
position de départ et les coups qui la suivent. Aucun code d'échecs n'existe encore. L'ADR
[0027](0027-competition-contexte-distinct.md) laisse hors périmètre les coups des parties et note
que le contexte qui les porterait n'est pas créé. L'ADR [0028](0028-retour-a-la-vie-du-club.md)
place la vie du club et les compétitions en priorité : ce besoin n'en fait pas partie, et il est
demandé quand même.

Ce que l'on sait :

- la légalité d'un coup, la lecture de la FEN, de la notation algébrique (SAN) et du PGN sont des
  règles des échecs qu'une bibliothèque fournit déjà. `chesslib` (Apache 2.0) annonce la
  génération des coups légaux, la FEN, la SAN et la lecture de PGN. Elle n'est pas sur Maven
  Central (le groupe `com.github.bhlangonijr` y renvoie 404) mais sur JitPack, qui construit les
  versions à partir de GitHub ;
- le langage de ce besoin (partie, position de départ, coup joué, demi-coup) n'est ni celui de la
  gestion de club (club, licence, adhésion) ni celui de la compétition (rencontre, ronde,
  échiquier, composition).

Ce que l'on ignore : la compatibilité de `chesslib` avec Java 26, le détail de son API de PGN et
la convention qu'elle suit pour la case « en passant » de la FEN.

## Décision

Nous créons un bounded context `chessmoves`, package de premier niveau à côté de `clubmanagement`
(voir [0002](0002-monolithe-modulaire.md)). Son nom est anglais, comme celui des autres contextes
et des types du code. Il porte la légalité des coups et le déroulement d'une partie : sa position
de départ, la suite des coups joués, et leur rejeu position par position.

- **`chesslib` derrière une couche anticorruption.** Le contexte définit son propre port, selon ses
  besoins (jouer un coup depuis une position, lire une notation). Seul un adaptateur dépend de
  `chesslib` : ni le domaine ni les cas d'usage, et aucun type de la bibliothèque ne traverse le
  port.
- **Séparé des autres contextes.** `chessmoves` ne dépend ni de `clubmanagement` ni de
  `competition`, et réciproquement. Une rencontre ne connaît que le résultat de chaque échiquier
  (0027) : rien ne relie une partie à une rencontre tant qu'un cas d'usage ne le demande pas.
- **Première slice : *Replay a game from its PGN*, sans persistance.** Le contexte n'a ni table
  ni migration tant qu'une slice n'a pas besoin de conserver une partie.
- **Pas de règle d'échecs dans le front-end** (voir [0009](0009-front-end-angular-separe.md)) :
  le back-end renvoie la position après chaque coup, le front l'affiche.

## Conséquences

- Une dépendance de production nouvelle, et un second dépôt Maven, JitPack, dans le `pom.xml` : le
  build dépend de sa disponibilité. Nous fixons une version.
- `architecture.ArchitectureTests` étend les règles hexagonales et l'indépendance des slices à
  `chessmoves`, et ajoute deux règles : `chessmoves` et les deux autres contextes ne dépendent pas
  l'un de l'autre, et seul l'adaptateur de `chesslib` dépend de la bibliothèque.
- Comme ce besoin sort de la priorité de l'ADR 0028, la slice reste petite : ni persistance, ni
  import de fichier, ni variantes ou commentaires, ni détection du mat ou de la nulle, ni lien avec
  une rencontre. Chacun attend un cas d'usage (YAGNI).
- Si Chess Decision reprend, il aura peut-être besoin de la légalité d'un coup. Nous ne décidons
  pas aujourd'hui s'il s'appuiera sur `chessmoves` ou sur sa propre traduction de `chesslib` : la
  duplication est acceptable tant qu'un exemple ne montre pas un sens commun.
- La première slice commence par caractériser `chesslib` sur la FEN (case « en passant »,
  compteurs) au lieu de deviner ses conventions.

## Options écartées

- **Garder les coups dans `clubmanagement`** : une partie n'a rien à voir avec une licence ou une
  adhésion (voir [0002](0002-monolithe-modulaire.md)).
- **Les mettre dans `competition`** : une partie existe sans rencontre, et l'ADR 0027 les exclut.
- **Nommer le contexte « Parties »** : un mot français pour un identifiant de package, alors que
  les autres contextes portent un nom anglais.
- **Écrire nous-mêmes les règles des échecs** : le roque, la prise en passant, la promotion et les
  clouages sont un domaine large que `chesslib` couvre déjà.
- **Une bibliothèque d'échecs côté Angular** : elle mettrait des règles métier dans le front-end,
  contre l'ADR 0009.
