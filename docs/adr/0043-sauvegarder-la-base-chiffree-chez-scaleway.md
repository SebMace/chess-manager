# 43. Sauvegarder la base, chiffrée, chez Scaleway

Date : 2026-12-31

## Statut

Acceptée. Précise [0041](0041-heberger-chess-manager-sur-un-serveur-prive.md) pour la sauvegarde.

## Contexte

L'ADR 0041 demande un export quotidien de la base, copié hors du serveur, conservé 30 jours, et une
restauration essayée avant la première démonstration. La copie ne doit pas dépendre de l'ordinateur
du porteur du projet. L'application accueillera quatre à cinq personnes.

## Décision

- Le serveur exporte la base chaque jour (`pg_dump`), chiffre l'export avec [age](https://age-encryption.org/)
  et l'envoie dans un bucket privé de Scaleway Object Storage, à Paris.
- Le serveur ne connaît que la clé publique. La clé privée reste chez le porteur du projet.
- La clé d'accès du serveur ne permet que d'écrire des objets. Le bucket garde les versions, et ses
  règles suppriment les sauvegardes après 30 jours, puis leurs anciennes versions 7 jours plus tard.
- Un service d'alerte (healthchecks.io) prévient d'un échec, et aussi de l'absence de sauvegarde.
- La restauration se fait à la main, dans une base vide. La CI rejoue sauvegarde et restauration sur
  une vraie base, contre un stockage de substitution.

## Conséquences

- Une nouvelle dépendance sur le serveur, `age`, et deux services extérieurs.
- Un serveur compromis ne peut ni lire ni supprimer les sauvegardes déjà envoyées. Il peut en
  revanche les écraser : les originaux ne restent alors que 7 jours, et il faut s'en apercevoir dans
  ce délai.
- Une sauvegarde reste visible 30 jours et disparaît réellement au bout de 37 jours environ.
- **Perdre la clé privée rend toutes les sauvegardes illisibles.**
- Jusqu'à un jour de saisie peut être perdu.
- La CI ne prouve rien sur Scaleway : un envoi et une restauration réels sont à faire avant la mise en
  ligne.
- Un futur site WordPress pourra déposer ses sauvegardes dans le même bucket, sous son propre préfixe.

## Options écartées

- **Sauvegarde du serveur par son hébergeur** : durée courte, et même compte que le serveur.
- **Copie tirée depuis l'ordinateur du porteur** : elle s'arrête quand il est éteint.
- **Verrouillage des objets** (object lock) : protège aussi contre le titulaire du compte, mais ne se
  règle qu'avec des outils en ligne de commande ; les versions et une clé sans suppression suffisent.
- **Envoi sans chiffrement** : le fournisseur pourrait lire les données.
