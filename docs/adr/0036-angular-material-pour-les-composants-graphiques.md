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

Tous les écrans utilisent ses composants. `front-end/src/styles.css` ne garde que ce que Material
ne fournit pas : la mise en page, les avis et les écrans d'échecs, avec les couleurs du thème.
L'échiquier reste `cm-chessboard` (ADR [0033](0033-cm-chessboard-pour-l-echiquier.md)).

## Conséquences

- Deux dépendances de production de plus, à faire évoluer avec la version d'Angular.
- Ces écrans n'utilisent pas les formulaires d'Angular : `shared/invalid.ts` met en erreur un champ
  Material quand l'écran le décide.
- La liste des communes et la bulle d'aide du téléchargement restent écrites par nous, habillées
  aux couleurs du thème.
- Le bundle initial dépasse le budget d'alerte d'`angular.json` (736 kB pour 500 kB, erreur à
  1 MB). Le chargement différé des routes est le levier à essayer en premier.

## Options écartées

- **Continuer avec notre CSS** : pas de dépendance, mais le style, l'accessibilité et les états de
  chaque composant restent à écrire et à entretenir.
