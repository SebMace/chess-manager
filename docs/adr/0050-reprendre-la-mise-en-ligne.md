# 50. Reprendre la mise en ligne

Date : 2027-01-02

## Statut

Acceptée. Précise [0046](0046-priorite-aux-utilisateurs-et-report-de-la-mise-en-ligne.md), dont elle
lève le report.

## Contexte

L'ADR 0046 a reporté la mise en ligne, sans date, pour construire d'abord les comptes et les parties
privées. Ils sont livrés. Le porteur du projet veut voir l'application fonctionner en ligne avant la
suite des slices.

## Décision

- Nous préparons la mise en ligne maintenant. La slice « session expirée pendant une saisie » vient
  après.
- Les conditions de l'ADR [0047](0047-identifier-les-utilisateurs-et-donner-un-proprietaire-aux-parties.md)
  restent : clubs et compétitions fermés dans l'application déployée, essais de connexion répétés
  freinés ; le mot de passe du proxy n'est retiré qu'après.
- Les clubs et compétitions sont fermés par un réglage,
  `chess-manager.clubs-and-competitions`, vrai par défaut et faux dans `deploy/compose.yaml`. L'API
  les refuse (`403`) et les écrans, qui demandent ce qui est ouvert, ne les proposent pas.

## Conséquences

- Les nouveaux travaux d'infrastructure nécessaires à la mise en ligne reprennent.
- Une partie conservée en ligne est une donnée réelle : la sauvegarde (ADR
  [0043](0043-sauvegarder-la-base-chiffree-chez-scaleway.md)) est à essayer avant de s'y fier.
- Rouvrir les clubs en ligne demandera d'abord des droits sur leurs données.

## Options écartées

- **Attendre la slice suivante** : elle évite de perdre des coups, mais n'empêche pas d'utiliser
  l'application.
- **Retirer le code des clubs de la construction déployée** : deux applications à vérifier au lieu
  d'un réglage.
