# 38. Un MVP des parties, montrable et déployable

Date : 2026-12-29

## Statut

Acceptée. Complète [0032](0032-les-parties-sur-echiquier-deviennent-la-priorite.md) et précise
[0019](0019-authentification-differee.md) pour une démonstration privée.
Précisée par [0042](0042-partager-temporairement-un-espace-entre-beta-testeurs.md).

## Contexte

Depuis l'ADR 0032, la priorité est aux parties. Le porteur du projet veut maintenant un produit que
l'on peut montrer, puis déployer rapidement.

La PR #31 proposait une plateforme de clubs avec Orléans comme club pilote (ADR 0030) et un passage à
la licence AGPL pour intégrer un viewer PGN sous GPL (ADR 0031). Elle n'a pas été fusionnée. Depuis,
le contexte `chessmoves` existe, les parties sont conservées en base et l'échiquier est
`cm-chessboard` (ADR [0033](0033-cm-chessboard-pour-l-echiquier.md)).

## Décision

Nous donnons la priorité à un MVP des parties :

1. saisir une partie ;
2. la conserver ;
3. afficher la liste des parties ;
4. consulter et rejouer une partie ;
5. télécharger ou copier son PGN ;
6. supprimer une partie.

Le MVP ne dépend d'aucun club réel (Orléans compris), de la FFE, de Lichess, de la gestion de club,
d'une authentification, ni d'un lien entre une partie et un joueur, un club ou une rencontre. Un club
peut servir d'exemple ou de donnée de démonstration, jamais de règle du domaine ou de
l'architecture.

La vie des clubs reste la vision à long terme. Les parties seront rattachées à des utilisateurs, à
des clubs et à des rencontres progressivement, chaque rattachement avec son cas d'usage.

La licence reste MIT tant qu'aucune dépendance sous GPL ou AGPL n'est réellement intégrée. Les ADR
0030 et 0031 de la PR #31 ne sont pas repris ; leurs numéros restent inutilisés.

Une démonstration privée est acceptable sans authentification : en local, ou avec un accès réservé à
des personnes connues, et avec des noms fictifs. L'ouverture au public ou à plusieurs utilisateurs
demande d'abord de sécuriser l'API.

## Conséquences

- Les six capacités sont livrées sur `main`. Ce qui reste pour montrer le MVP à distance est son
  déploiement : aucun emballage ni configuration de production n'existe.
- La manière d'héberger et de restreindre l'accès reste à décider, dans son propre ADR.
- Tant que l'API n'est pas sécurisée, toute personne qui la joint lit, crée et supprime les parties.
- Rattacher plus tard une partie à un utilisateur ou à un club demandera une migration et une
  décision sur les parties déjà conservées (ADR
  [0034](0034-conserver-les-parties-en-base.md)).

## Options écartées

- **Fusionner ou rebaser la PR #31** : trop ancienne et contraire au code actuel (contexte
  ChessMoves, PGN conservé, priorité aux parties).
- **Attendre l'authentification pour montrer le produit** : retarde la démonstration sans rien
  apporter à une démonstration privée.
- **Orléans comme club pilote du MVP** : le MVP n'a besoin d'aucun club.
