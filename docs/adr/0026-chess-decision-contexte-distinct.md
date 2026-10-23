# 26. Chess Decision, un bounded context distinct, sans la transcription des parties

Date : 2026-10-23

## Statut

Acceptée. Tranche la question laissée ouverte par [0020](0020-priorite-a-chess-decision.md).

## Contexte

L'ADR 0020 laisse ouverte la question de faire de Chess Decision un bounded context distinct. La
première slice, *Confront the candidate moves of a position*, va créer son premier package.

Une autre responsabilité a été envisagée pour Chess Decision : saisir les coups d'une partie
depuis sa feuille de partie, par exemple lors d'une ronde d'interclub. Les deux capacités
s'appuient sur les règles des échecs (lecture de la FEN et de la notation, légalité d'un coup).
Leurs modèles divergent pourtant :

- **Langage** : Chess Decision parle de position, de coup candidat, de thème, de plan et de
  retour ; la transcription parle de partie, de coups joués, des Blancs et des Noirs, de résultat,
  de ronde et d'échiquier.
- **Invariants** : Chess Decision étudie une position isolée, sans historique ; une partie
  transcrite est une suite de coups légale depuis la position initiale, avec un résultat
  cohérent, et sa saisie doit traiter des feuilles imparfaites (coup mal noté ou ambigu, feuille
  arrêtée avant la fin).
- **Utilisateurs et données** : Chess Decision sert la progression personnelle d'un joueur et
  fonctionne sans la FFE ; la transcription sert un club et une compétition fédérale, avec des
  données de joueurs.

Aucune ronde ni aucune partie n'existe encore dans le code.

## Décision

Nous faisons de Chess Decision un bounded context distinct, dans le package de premier niveau
`chessdecision`, à côté de `clubmanagement`. Il ne connaît que des positions et le raisonnement
d'un joueur sur elles.

La transcription des parties n'appartient pas à Chess Decision. Elle appartiendra à un bounded
context **Parties**, créé avec sa première slice. Les compétitions feront référence à une partie
par son identifiant ; Chess Decision, en aval, pourra recevoir une position issue d'une partie,
sans rien savoir des clubs, des rondes ni des compétitions.

Chess Decision et Club Management ne dépendent pas l'un de l'autre (Separate Ways).

Les règles des échecs viennent d'une bibliothèque, que chaque contexte traduit derrière sa propre
couche anticorruption ; aucun modèle d'échecs n'est partagé entre les contextes.

## Conséquences

- Chess Decision reste indépendant de la FFE et des clubs, comme le veut 0020.
- ArchUnit vérifiera, quand le package `chessdecision` existera, les mêmes règles hexagonales que
  pour `clubmanagement` et l'absence de dépendance entre les deux contextes.
- Deux contextes traduiront peut-être les mêmes notions de la bibliothèque (position, coup) : on
  accepte cette duplication tant qu'un exemple ne montre pas leur sens commun.
- Saisir une partie d'interclub demandera d'abord de choisir l'ordre des slices : une partie
  transcrite sans compétition, ou les rondes avant la transcription.

## Options écartées

- **Confier la transcription à Chess Decision** : il deviendrait « tout ce qui touche aux échecs »,
  mêlerait historique d'une partie et position isolée, et dépendrait des clubs et des compétitions
  fédérales.
- **Confier la transcription à Club Management** : une partie d'interclub relève de la
  compétition, pas de l'administration d'un club.
- **Un Shared Kernel des règles des échecs** : lierait les cycles de vie des contextes sans
  exemple qui le justifie ; la bibliothèque fournit déjà les règles.
- **Garder Chess Decision dans `clubmanagement`** : langage, utilisateurs et données divergent
  (voir [0002](0002-monolithe-modulaire.md)).
