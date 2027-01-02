# 46. Reporter la mise en ligne et donner la priorité aux utilisateurs

Date : 2027-01-01

## Statut

Acceptée. Remplace la priorité de [0032](0032-les-parties-sur-echiquier-deviennent-la-priorite.md) et
le calendrier de [0038](0038-un-mvp-des-parties-montrable-et-deployable.md). Précisée par
[0050](0050-reprendre-la-mise-en-ligne.md), qui lève le report.

## Contexte

Le blog du porteur du projet, <https://sebastienmace.fr>, est en ligne ; il présentera ses projets,
dont Chess Manager. L'application est emballée pour un serveur, mais tout le monde y partagerait les
mêmes parties (ADR [0042](0042-partager-temporairement-un-espace-entre-beta-testeurs.md)), et des
fonctionnalités restent à consolider avant d'inviter des bêta-testeurs.

## Décision

- Nous reportons la mise en ligne de Chess Manager, sans date, pour construire d'abord le bounded
  context de la gestion des utilisateurs et de l'authentification.
- La priorité est le développement fonctionnel et la qualité, à commencer par des comptes et des
  parties privées pour chaque utilisateur.
- Nous conservons le travail sur le déploiement, Docker, l'hébergement, la sécurité et les
  sauvegardes. Les nouveaux travaux d'infrastructure sont suspendus, sauf s'ils sont indispensables au
  développement.

## Conséquences

- Aucun serveur n'est à commander pour l'instant ; l'ADR
  [0049](0049-louer-le-serveur-chez-pulseheberg.md) reste proposée et ses prix seront à relire.
- Le déploiement reste vérifié par la CI, et doit le rester avec les changements à venir.
- L'espace partagé de l'ADR 0042 ne sera pas ouvert tel quel.

## Options écartées

- **Mettre en ligne maintenant avec un espace partagé** : les testeurs verraient et pourraient
  supprimer les parties des autres.
