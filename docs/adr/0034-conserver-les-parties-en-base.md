# 34. Les parties conservées sont en base, au format PGN

Date : 2026-12-26

## Statut

Acceptée. Le choix « aucun propriétaire » est remplacé par
[0047](0047-identifier-les-utilisateurs-et-donner-un-proprietaire-aux-parties.md).

## Contexte

Le porteur du projet veut saisir une partie, la conserver au format PGN, puis la rejouer. *Replay
a game from its PGN* sait déjà relire un PGN. La persistance existante est PostgreSQL, avec JDBC
(ADR [0006](0006-postgresql-et-jdbc-sans-jpa.md)) et Flyway (ADR
[0007](0007-flyway-pour-le-schema.md)).

Aucun cas d'usage ne dit encore à qui appartient une partie : les habilitations et le lien avec
les clubs viendront ensuite.

## Décision

Nous conservons chaque partie dans PostgreSQL.

- **Contenu.** Un identifiant attribué par le serveur et le texte PGN complet : les sept
  étiquettes obligatoires, et des coups terminés par le résultat, ou `*` s'il est inconnu.
- **Aucun propriétaire.** Une partie n'est liée ni à un club ni à un utilisateur.
- **Accès.** `chessmoves` définit un port pour conserver et relire une partie. Seul un adaptateur
  connaît la base.
- **Développement.** Le profil `dev` ne vide pas les parties à son démarrage, contrairement aux
  données de démonstration.

## Conséquences

- La slice *Keep a game* ajoute une table et sa migration.
- La sauvegarde de la base couvre les parties, et le PGN reste exportable tel quel.
- Des colonnes de recherche (joueur, date) ne seront ajoutées que lorsqu'un cas d'usage les
  demandera.
- Les noms des joueurs sont des données personnelles : *Keep a game* met à jour le registre des
  traitements. Sans authentification (ADR [0019](0019-authentification-differee.md)),
  l'application reste locale et toute partie est lisible par qui joint l'API.
- Lier plus tard une partie à un utilisateur ou à un club demandera une migration, et de décider
  du sort des parties déjà conservées.

## Options écartées

- **Un fichier PGN par partie sur le disque** : lisible hors de l'application, mais une seconde
  sauvegarde à organiser et un répertoire à partager entre instances.
- **Lier dès maintenant la partie à un club ou à un utilisateur** : aucune habilitation n'existe
  encore.
