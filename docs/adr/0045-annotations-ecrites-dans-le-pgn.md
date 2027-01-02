# 45. Les annotations d'une partie saisie sont écrites dans son PGN

Date : 2027-01-01

## Statut

Acceptée (le 2 janvier 2027)

## Contexte

Le joueur veut juger, évaluer et commenter les coups d'une partie terminée et de ses variantes.
Les variantes sont déjà écrites dans le PGN de la partie (ADR
[0037](0037-variantes-ecrites-dans-le-pgn.md)), qui laissait les annotations ouvertes.

## Décision

Nous écrivons les annotations d'une partie saisie dans son PGN. Le domaine `Game` les porte. Un
jugement s'écrit avec son code numérique (`$1` pour « ! »), un commentaire s'écrit entre accolades, sur une seule ligne,
et ne peut pas contenir « } ».
`chesslib` les écarte à la lecture : notre adaptateur les relit. Toute réécriture les conserve.

## Conséquences

- Ni table ni migration.
- Une seule analyse par partie.
- Notre lecteur du PGN s'enrichit à chaque nouveau signe.
- Deux écritures simultanées sur la même partie : la dernière gagne.
- Un PGN importé n'est pas réécrit : il ne s'annote pas.

## Options écartées

- **Un agrégat d'analyse séparé**, avec sa table et un auteur : tant que plusieurs analyses d'une
  même partie ne sont pas demandées, et que personne ne se connecte.
