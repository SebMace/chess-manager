# 0037. Les variantes d'une partie sont écrites dans son PGN

Date : 2026-12-29

## Statut

Proposée

## Contexte

Sur une partie conservée, le joueur propose d'autres coups à la place d'un coup joué. Une partie
conservée est son PGN (voir [0034](0034-conserver-les-parties-en-base.md)) et `chesslib` reste
derrière un port de `chessmoves` (voir [0029](0029-chessmoves-contexte-distinct.md)). La norme PGN
écrit les variantes entre parenthèses, après le coup qu'elles remplacent.

Constaté avec `chesslib` 1.3.7 : `getHalfMoves()` ne garde que la ligne principale, et
`getVariations()` est une liste à plat. Une variante dans une variante y perd son parent, et la
position d'une variante compte les coups des variantes précédentes : dans
« 1. e4 e5 2. Cf3 (2. Fc4) 2... Cc6 (2... d6) », `d6` est rangé au cinquième demi-coup au lieu du
quatrième.

## Décision

- Les variantes appartiennent à la partie (`Game`), qui n'en accepte que de légales, à la place
  d'un coup joué.
- Aucune variante sur une partie en cours (sans résultat, sauvegardée provisoirement) : le joueur
  termine d'abord sa saisie.
- Elles sont conservées dans le PGN de la partie : ni table ni migration.
- Notre adaptateur lit la structure des parenthèses ; la légalité des coups reste aux règles.

## Conséquences

- Le PGN téléchargé contient les variantes et se relit dans d'autres logiciels.
- Les commentaires et les signes d'*Annotate a move* pourront suivre le même chemin.
- La lecture de la structure est à nous : ses cas (commentaires, signes, variantes imbriquées)
  sont à tester ici.
- Proposer une variante réécrit tout le PGN avec notre écriture. Rien ne s'y perd tant que seule
  l'application écrit les parties conservées ; ce qu'on y ajoutera (commentaires, signes, balises
  d'un PGN importé) devra survivre à cette réécriture.
- Seule la consultation d'une partie conservée montre les variantes ; « Rejouer » un PGN collé les
  ignore, comme auparavant.

## Options écartées

- **Une table des variantes** : le PGN ne dirait plus toute la partie, et il faudrait une
  migration.
- **S'appuyer sur `getVariations()`** : faux dès la deuxième variante d'une partie.
