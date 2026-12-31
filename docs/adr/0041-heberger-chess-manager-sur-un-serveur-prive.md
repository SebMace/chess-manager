# 41. Héberger Chess Manager sur un serveur, avec un accès par mot de passe

Date : 2026-12-30

## Statut

Acceptée. Complète [0038](0038-un-mvp-des-parties-montrable-et-deployable.md) et remplace le dernier
paragraphe de la décision de [0007](0007-flyway-pour-le-schema.md). Précisée par
[0042](0042-partager-temporairement-un-espace-entre-beta-testeurs.md) et
[0043](0043-sauvegarder-la-base-chiffree-chez-scaleway.md). Son adresse est remplacée par
[0044](0044-servir-chess-manager-sur-son-sous-domaine.md).

## Contexte

Le porteur du projet veut montrer Chess Manager à distance : une personne ouvre une adresse Internet
depuis chez elle. L'application fera partie de son site personnel, à l'adresse
`www.sebastienmace.fr/chessmanager`. Cette adresse pourra changer. Le nom de domaine était disponible
chez OVHcloud le 30 décembre 2026 ; il reste à l'acheter. La racine du site accueillera plus tard un
portail et un blog.

L'API n'a aucune authentification : toute personne qui la joint lit, crée et supprime les données
(ADR 0019 et 0038). Il n'existe ni emballage, ni configuration de production, ni sauvegarde.

Constaté dans le code : le front suppose qu'il est servi à la racine du site (`<base href="/">`,
appels à `/api/…`, pièces de l'échiquier sous `/chessboard/`).

## Décision

- **Serveur** : un serveur virtuel loué en France, avec trois conteneurs : un proxy (Caddy), le
  back-end et PostgreSQL. Seul le proxy est joignable depuis Internet.
- **Adresse** : `https://www.sebastienmace.fr/chessmanager/`. Le domaine sans `www` redirige. La
  racine du site reste libre et publique pour le portail et le blog, qui n'appartiennent pas à ce
  dépôt.
- **Adresse déplaçable** : le chemin `/chessmanager` est un réglage de construction et du proxy.
  Aucun code ne le nomme : le front utilise des adresses relatives, le back-end l'ignore.
- **Accès** : mot de passe demandé par le proxy sur tout `/chessmanager/`, API comprise, en HTTPS
  seulement. Un identifiant par personne, pour pouvoir en retirer un.
- **Données** : seulement des données fictives (ADR 0038), tant que les règles de confidentialité et
  d'isolation des données ne sont pas établies. Le profil `dev`, qui vide des tables, n'est jamais
  activé.
- **Sauvegarde** : un export quotidien de la base, copié hors du serveur, conservé 30 jours. La
  restauration est essayée avant la première démonstration.
- **Schéma** : à partir du premier déploiement, les migrations préservent les données. Les
  migrations existantes restent telles quelles, sans fusion.
- **Mise à jour** : à la demande, par une commande sur le serveur, depuis `main`. Pas de déploiement
  automatique pour l'instant.

## Conséquences

- Aucun code d'authentification à écrire, mais l'application ne sait pas qui l'utilise : toute
  personne admise peut tout modifier et supprimer, y compris les clubs et les membres.
- Il faut administrer un serveur : mises à jour du système, surveillance des sauvegardes.
- Le front doit changer avant le premier déploiement pour fonctionner sous un chemin.
- La construction dépend de JitPack, seul dépôt de `chesslib`.
- Le registre des traitements mentionne l'hébergeur, les sauvegardes et les journaux du proxy, qui
  contiennent des adresses IP.
- Ouvrir au public ou à plusieurs utilisateurs demandera une authentification, dans son propre ADR.

## Coûts estimés

Le domaine est relevé le 30 décembre 2026 sur la page de commande d'OVHcloud. Le serveur est relevé
le même jour sur un comparateur, à confirmer chez le fournisseur avant la commande.

| Poste | Prix |
|---|---|
| Serveur (OVHcloud VPS-1, 2 vCœurs, 4 Go) | 3,81 € HT par mois avec engagement d'un an, 4,49 € sans |
| Domaine `.fr` (OVHcloud) | 4,99 € HT la première année, puis 7,79 € HT par an |
| Total | environ 5 à 6 € TTC par mois |

L'« hébergement web » mutualisé d'OVHcloud ne convient pas : il ne fait tourner ni le back-end Java
ni PostgreSQL.

## Options écartées

- **Plateforme gérée** (Clever Cloud, Scalingo) : moins d'administration, mais environ 11 à 22 € par
  mois selon les sources, et le chemin `/chessmanager` sur un site partagé y est moins direct.
- **Sous-domaine `chess.sebastienmace.fr`** : plus simple techniquement, écarté par le porteur du
  projet au profit d'un chemin de son site.
- **Ordinateur à domicile** : pas de loyer, mais expose le réseau du domicile et dépend de sa
  disponibilité.
- **Site public sans mot de passe** : n'importe qui pourrait supprimer les parties.
- **Attendre l'authentification** : retarde la démonstration (ADR 0038).

## Sources des prix du serveur et des plateformes

- <https://vpspascher.fr/hebergeurs/ovh>
- <https://pethost.dev/blog/european-hosting-postgres-flat-price/>
