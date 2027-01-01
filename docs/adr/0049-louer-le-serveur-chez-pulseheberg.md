# 49. Louer le serveur chez PulseHeberg

Date : 2027-01-01

## Statut

Proposée, à accepter à la commande du serveur. Précise
[0041](0041-heberger-chess-manager-sur-un-serveur-prive.md), dont seul le fournisseur du serveur
change.

## Contexte

L'ADR 0041 prévoyait un VPS OVHcloud. Les VPS OVHcloud sont indisponibles dans la localisation
recherchée. Le 1er janvier 2027, la création du compte chez PulseHeberg n'a pas abouti : aucun serveur n'a été
commandé ni essayé. Aucun hébergeur n'est retenu à ce jour, et la mise en ligne est reportée jusqu'à
ce que l'application soit plus conséquente (ADR
[0046](0046-priorite-aux-utilisateurs-et-report-de-la-mise-en-ligne.md)).

## Décision

- Le serveur est un VPS ECO-8 de PulseHeberg, en France : 4 vCPU, 8 Go, 80 Go NVMe, Ubuntu 24.04,
  6 € TTC par mois.
- Le nom de domaine reste chez OVHcloud.
- Le déploiement, l'accès, HTTPS et la sauvegarde chez Scaleway (ADR 0043) ne changent pas.

## Conséquences

- Aucun script ni conteneur ne change.
- Deux fournisseurs au lieu d'un pour le serveur et le domaine.
- Les snapshots ne sont pas inclus, et les sauvegardes du fournisseur ne sont pas contractuelles.
- Le processeur est partagé : un usage proche du maximum pendant plus de deux heures peut être limité.

## Options écartées

- **Attendre un VPS OVHcloud** : retarde la mise en ligne.
