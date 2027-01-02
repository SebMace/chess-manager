# 42. Partager temporairement un même espace entre les bêta-testeurs

Date : 2026-12-31

## Statut

Terminée : chacun a désormais ses parties ([0047](0047-identifier-les-utilisateurs-et-donner-un-proprietaire-aux-parties.md)).
Acceptée à titre temporaire, elle précisait [0038](0038-un-mvp-des-parties-montrable-et-deployable.md) et
[0041](0041-heberger-chess-manager-sur-un-serveur-prive.md) pour la première bêta privée.

## Contexte

La première bêta privée réunit quelques personnes connues. L'application ne sait pas qui l'utilise :
le proxy laisse entrer, puis tout le monde voit les mêmes données. L'ADR 0038 demande de sécuriser
l'API avant d'ouvrir à plusieurs utilisateurs, et l'ADR 0041 renvoie cette authentification à un
ADR à venir. L'attendre retarderait les premiers retours.

## Décision

Nous acceptons, pour la première bêta privée seulement, que les testeurs partagent un seul espace :

- chacun a son propre accès, que l'on peut retirer ;
- chacun peut tout voir, ajouter et modifier, et supprimer n'importe quelle partie, y compris ce
  qu'un autre a saisi ;
- l'espace ne contient que des données de démonstration et des noms fictifs ;
- chaque testeur en est prévenu avant de recevoir son accès.

Les véritables parties du porteur du projet ne vont pas dans cet espace. Elles restent sur son
ordinateur, sans seconde instance hébergée, tant que les utilisateurs ne sont pas identifiés et que
les parties n'ont pas de propriétaire. Chacun devra alors retrouver ses parties, y compris depuis son
téléphone.

Cette décision prend fin à la première de ces échéances :

- les utilisateurs sont identifiés et chaque partie a un propriétaire ;
- des données réelles doivent entrer dans l'espace partagé ;
- l'application doit s'ouvrir à des personnes inconnues ou au public.

Dans les deux derniers cas, l'identification et la propriété des données sont livrées d'abord.

## Conséquences

- La bêta peut commencer sans code d'authentification.
- Une partie peut être perdue parce qu'un testeur la supprime, ou réécrite par un autre : la
  dernière écriture l'emporte. La sauvegarde prévue ne permettra
  que de revenir à l'état d'un export.
- Rien n'empêche techniquement un testeur de saisir un nom réel : la règle repose sur la consigne.
- Les parties saisies avant l'identification des utilisateurs n'auront pas de propriétaire.

## Options écartées

- **Attendre l'authentification** : retarde les retours sur la saisie des parties.
- **Une instance par testeur** : autant d'applications et de bases à exploiter que de testeurs.
- **Une seconde instance pour les parties du porteur du projet** : une application et une base de plus
  à mettre à jour et à sauvegarder, pour un besoin que la propriété des parties couvrira.
