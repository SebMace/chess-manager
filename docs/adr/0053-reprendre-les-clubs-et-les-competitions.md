# 53. Reprendre les slices des clubs et des compétitions

Date : 2027-01-02

## Statut

Acceptée. Précise [0032](0032-les-parties-sur-echiquier-deviennent-la-priorite.md), dont elle lève la
pause sur la gestion de club et les compétitions.

## Contexte

L'ADR 0032 ne planifie aucune nouvelle slice dans la gestion de club ni dans les compétitions. Le
Product Owner veut que les agents des quatre bounded contexts travaillent en parallèle
([0052](0052-l-architecte-coordonne-les-agents.md), proposée). Sans levée de la pause, deux d'entre
eux n'auraient rien à faire.

## Décision

De nouvelles slices peuvent être planifiées et livrées dans `clubmanagement` et `competition`. Le
Product Owner les choisit, et chacune passe au crible YAGNI (`AGENTS.md` §4.1).

## Conséquences

- Les clubs et les compétitions restent fermés dans l'application déployée
  ([0050](0050-reprendre-la-mise-en-ligne.md)) : ces slices ne se voient qu'en développement.
- Quatre contextes avancent à la fois, avec plus de bilans à lire.

## Options écartées

- **Garder la pause** : seuls `chessmoves` et `accounts` travailleraient, et tous deux touchent
  l'écran de saisie.
