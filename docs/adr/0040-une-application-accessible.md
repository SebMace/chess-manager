# 40. Une application accessible, au niveau WCAG 2.2 AA

Date : 2026-12-29

## Statut

Acceptée

## Contexte

Chess Manager doit pouvoir être utilisé par le plus grand nombre, notamment par les personnes dys
(dyslexie, dyspraxie…). « Le plus accessible possible » ne se vérifie pas : il faut une cible.

WCAG est la norme internationale d'accessibilité du web. Le référentiel français, le RGAA, s'en
inspire. Elle couvre mal certains besoins des personnes dys.

Le front-end utilise Angular Material (ADR
[0036](0036-angular-material-pour-les-composants-graphiques.md)) et `cm-chessboard` (ADR
[0033](0033-cm-chessboard-pour-l-echiquier.md)). `cm-chessboard` fournit une extension
d'accessibilité que l'application n'utilise pas. Les écrans actuels n'ont pas été audités.

## Décision

Nous visons le niveau **AA de WCAG 2.2** pour tout écran créé ou modifié.

Nous y ajoutons ces règles de lecture :

- texte aligné à gauche, jamais justifié ;
- phrases courtes et mots simples dans l'interface ;
- interlignes aérés ;
- agrandir le texte ne masque rien et ne casse rien ;
- aucune information n'est donnée par la seule couleur.

Toute action se fait au clavier, y compris sur l'échiquier.

L'accessibilité fait partie de chaque slice qui touche un écran. Elle n'est pas un chantier séparé.

## Conséquences

- Une slice avec écran vérifie le clavier, les noms lus par un lecteur d'écran et le texte agrandi.
- Les écrans existants sont mis à niveau quand on les modifie. Un audit complet, s'il devient
  utile, sera une slice à part.
- L'échiquier demandera le plus de travail. Activer l'extension de `cm-chessboard` est le premier
  essai à proposer dans `docs/slices.md`.
- Nous ne pouvons pas annoncer que l'application est conforme sans audit.
- Le contrôle reste manuel pour l'instant. Un contrôle automatique (par exemple axe-core) serait une
  nouvelle dépendance, à décider à part ; il ne détecte qu'une partie des défauts.

## Options écartées

- **« Le plus accessible possible », sans cible** : impossible à vérifier.
- **Le niveau AAA** : trop exigeant pour l'ensemble d'une application.
- **Une police spéciale dyslexie par défaut** : son bénéfice n'est pas établi. L'utilisateur garde
  la possibilité d'imposer ses propres polices et espacements.
- **Un agent dédié à l'accessibilité** : rien à lui confier de plus que cette décision pour
  l'instant.
