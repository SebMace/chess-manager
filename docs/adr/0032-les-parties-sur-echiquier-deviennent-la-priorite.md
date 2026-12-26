# 32. Les parties sur échiquier deviennent la priorité

Date : 2026-12-26

## Statut

Acceptée. Remplace la priorité de l'ADR [0028](0028-retour-a-la-vie-du-club.md). Remplace aussi les
points 5 (Chess Moves n'est pas un contexte) et 7 (Lichess est l'outil de saisie) de l'ADR 0030,
« Recentrer ChessManager sur la vie des clubs », encore dans la PR #31 à cette date.

## Contexte

Le porteur du projet veut passer au cœur du produit : lire des parties et les écrire sur un
échiquier. Plus tard, il veut pouvoir dicter une partie, puis photographier sa feuille avec son
téléphone pour que Chess Manager la reconnaisse et la transcrive.

L'ADR 0030 confiait la saisie à Lichess et gardait le PGN comme un texte que le serveur
n'interprète pas. La lecture d'un PGN avec contrôle de la légalité des coups est déjà écrite dans
le contexte `chessmoves` (ADR [0029](0029-chessmoves-contexte-distinct.md)).

## Décision

Nous faisons de la lecture et de la saisie des parties sur un échiquier la priorité de Chess
Manager.

- Le contexte `chessmoves` de l'ADR 0029 est conservé : le back-end contrôle la légalité de chaque
  coup, le front-end n'applique aucune règle (ADR [0009](0009-front-end-angular-separe.md)).
- L'ordre est : rejouer une partie depuis son PGN, saisir une partie coup par coup, conserver une
  partie.
- La dictée et la photo viendront ensuite. Nous ne construisons rien pour elles aujourd'hui.

## Conséquences

- La gestion de club et les compétitions livrées restent ; aucune nouvelle slice n'y est planifiée.
- Conserver une partie demandera un schéma de base et nommera des joueurs : une migration à
  approuver et une ligne dans le registre des traitements.
- L'échiquier à l'écran demandera un composant : bibliothèque ou code maison, à choisir avec la
  première slice.
- Le reste de l'ADR 0030 (plateforme de clubs, rien de fédéral, rôles) n'est pas remis en cause ;
  la place des récits du club dans le backlog est à revoir avec la PR #31.

## Options écartées

- **Saisir dans Lichess et coller le PGN** : rien à construire pour la saisie, mais le porteur veut
  la saisie dans Chess Manager, et la dictée et la photo y aboutiront.
- **Vérifier les coups dans le front-end** : des règles métier dans l'écran, contre l'ADR 0009.
