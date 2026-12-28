# 36. Angular Material pour les composants graphiques

Date : 2026-12-28

## Statut

Acceptée

## Contexte

Le front-end s'habille avec du CSS écrit écran par écran : boutons, champs et cartes ne sont pas
harmonisés, et chaque nouveau composant (navigation dans les coups d'une partie, listes,
formulaires) demande son propre style, son focus clavier et ses états. Une démo jetable a montré
le rendu d'Angular Material sur l'écran de relecture d'une partie, sur un formulaire et sur un
tableau.

## Décision

Nous utilisons Angular Material (avec le CDK, licence MIT) pour les composants graphiques du
front-end. Le thème Material 3 est généré à partir du brun de l'échiquier
(`front-end/src/_theme-colors.scss`) et appliqué par `front-end/src/theme.scss`.

Les écrans sont migrés un par un, à l'occasion d'une évolution ou sur demande. L'échiquier reste
`cm-chessboard` (ADR [0033](0033-cm-chessboard-pour-l-echiquier.md)).

## Conséquences

- Deux dépendances de production de plus, à faire évoluer avec la version d'Angular.
- Tant que la migration n'est pas finie, des écrans Material côtoient des écrans au CSS actuel ;
  les couleurs de `styles.css` et du thème sont à tenir d'accord.
- Le poids du bundle initial augmentera à mesure des composants utilisés, à surveiller avec les
  budgets d'`angular.json`.

## Options écartées

- **Continuer avec notre CSS** : pas de dépendance, mais le style, l'accessibilité et les états de
  chaque composant restent à écrire et à entretenir.
