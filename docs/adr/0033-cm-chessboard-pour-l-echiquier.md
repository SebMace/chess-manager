# 33. cm-chessboard pour l'échiquier à l'écran

Date : 2026-12-26

## Statut

Acceptée

## Contexte

Rejouer puis saisir une partie demande un échiquier à l'écran, avec ses coordonnées et des pièces
lisibles. Le front-end n'applique aucune règle des échecs (ADR [0009](0009-front-end-angular-separe.md)).

## Décision

Nous utilisons `cm-chessboard` (licence MIT) avec son jeu de pièces « standard », issu de Wikimedia
Commons (CC BY-SA 3.0). Seul le composant `app-chess-board` en dépend. L'attribution des pièces est
affichée sous l'échiquier.

## Conséquences

- Une dépendance de production dans le front-end, sans types TypeScript : nous déclarons ce que
  nous utilisons dans `front-end/src/cm-chessboard.d.ts`.
- Le composant permet aussi de déplacer les pièces : la saisie coup par coup pourra s'appuyer
  dessus.
- Le dessin de l'échiquier demande un vrai navigateur : les tests de l'écran le remplacent par un
  composant factice.

## Options écartées

- **Le viewer PGN de Lichess** : sous GPL-3.0, et il ne sert qu'à relire.
- **Les pièces « Staunty »** fournies avec `cm-chessboard` : réservées à un usage non commercial
  (CC BY-NC-SA 4.0).
- **Un échiquier écrit par nous** : du code à entretenir pour une brique qui existe.
