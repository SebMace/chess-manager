# Registre des traitements de données personnelles

Ce registre décrit les traitements de données personnelles de Chess Manager, au sens de
l'article 30 du RGPD. Il suit le code : chaque slice qui ajoute, stocke ou expose une donnée
personnelle le met à jour dans la même branche.

Chess Manager n'est pas en production. Ce registre décrit l'état du code et les décisions encore
ouvertes ; il n'est pas un avis juridique. Il sera relu avant la mise en production.

## Rôles

- **Responsable du traitement** : à décider. Si chaque club utilise Chess Manager pour gérer ses
  adhérents, chaque club (l'association) est responsable des traitements de ses adhérents.
- **Sous-traitant** : à décider. L'éditeur ou l'hébergeur de Chess Manager serait alors
  sous-traitant des clubs, avec un contrat de sous-traitance (article 28).

Ce choix dépend du mode de distribution de l'application et sera fait avant la mise en production.

La gestion de club a repris le 23 octobre 2026 (voir `docs/slices.md`) avec l'enregistrement des
membres d'un club : le traitement 2 stocke désormais des données, pour ces membres seulement.
Le contexte Compétition (ADR 0027) ajoutera son propre traitement dès qu'une slice
stockera des compositions d'équipe : prénom, nom, identifiant FFE et Elo des joueurs alignés.
Chess Decision, qui n'est plus le produit phare (ADR 0028), n'en ajoutera un que s'il reprend.

## Traitement 1 — Annuaire des clubs

| Rubrique | Contenu |
|---|---|
| Finalité | Recenser les clubs d'un comité, leur siège, leur salle de jeu et leurs horaires d'ouverture. |
| Slices | *Create a club*, *Consult the clubs of a committee*, *Define the opening hours of a club*, *Consult the opening hours of a club* |
| Personnes concernées | Aucune directement : les données décrivent des associations (personnes morales). |
| Données | Nom du club, comité départemental, identifiant FFE du club, commune, adresse du siège social, adresse de la salle de jeu, sessions (jour, heures, activité, lieu). |
| Stockage | PostgreSQL : tables `club` et `club_session`. |
| Destinataires | Toute personne qui consulte les clubs d'un comité. |
| Durée de conservation | À décider : tant que le club existe ? |
| Transferts hors UE | Aucun. |

**Point de vigilance.** Le siège social d'une petite association est souvent le domicile de son
président ou de son secrétaire. Son adresse devient alors une donnée personnelle, et elle est
consultable par tous. Question ouverte : faut-il rendre publique l'adresse du siège, ou seulement
celle de la salle de jeu ?

## Traitement 2 — Personnes en relation avec un club

| Rubrique | Contenu |
|---|---|
| Finalité | Suivre les personnes en relation avec un club : prospects, membres licenciés, partenaires. |
| Slices | *Register a new member*, *Consult the members of a club*, *Register a prospect*, *Consult the prospects of a club* ; *Record a person*, *Update a person*, *Register a license*, *Register a partnership*, *Recognize an external player* (ces cinq cas d'usage n'existent qu'avec des fakes en mémoire) |
| Personnes concernées | Prospects, membres, partenaires ; probablement des mineurs. |
| Données | Prénom, nom, adresse électronique (facultative), identifiant FIDE, classement Elo et classement précédent, statut dans le club (prospect, membre, partenaire), identifiant FFE personnel, licence FFE par saison (type A ou B). |
| Stockage | PostgreSQL : tables `person`, `club_relationship` et `club_relationship_license`. Seules y sont écrites les données d'un membre inscrit par *Register a new member* : prénom, nom, identifiant FFE personnel, classement Elo (facultatif), titre FIDE (facultatif), club, type de licence par saison ; et celles d'un prospect inscrit par *Register a prospect* : prénom, nom, courriel (facultatif), club. L'identifiant FIDE n'est pas stocké. Les autres cas d'usage n'existent qu'avec des fakes en mémoire. |
| Destinataires | Toute personne connectée qui ouvre la page du club, là où les clubs sont ouverts : l'application n'a pas encore de rôles. Ils restent fermés dans l'application déployée (ADR 0053). Qui administre le serveur peut lire toute la base. |
| Base légale | À décider. Hypothèse : exécution du contrat d'adhésion pour un membre ; intérêt légitime ou consentement pour un prospect. |
| Durée de conservation | À décider, en particulier pour un prospect qui ne prend jamais de licence et pour un membre qui quitte le club. |
| Transferts hors UE | Aucun. |

**Point de vigilance.** Les membres d'un club sont probablement, pour une partie, des mineurs, et
leur liste est consultable sans authentification. Tant que les droits et autorisations n'existent
pas, la démonstration et le profil `dev` n'utilisent que des joueurs fictifs, et le profil `dev`
vide ces tables à chaque démarrage. Aucune donnée réelle ne doit y être saisie avant les décisions
des questions 1, 3, 4 et 5 ci-dessous.

## Traitement 3 — Parties d'échecs conservées

| Rubrique | Contenu |
|---|---|
| Finalité | Conserver les parties saisies pour les retrouver et les rejouer. |
| Slices | *Keep a game*, *Replay a kept game*, *Delete a kept game*, *Judge a move* |
| Rattachement | Chaque partie appartient au compte qui l'a conservée (ADR 0047) ; elle n'est liée ni à un club ni à une rencontre. |
| Personnes concernées | Les joueurs nommés dans une partie, qui ne sont pas forcément des utilisateurs de l'application ; probablement des mineurs. |
| Données | Nom des joueurs, tel que saisi (facultatif), coups de la partie, jugement et commentaire libre portés sur des coups, résultat, au format PGN. |
| Stockage | PostgreSQL : table `game` (identifiant, identifiant du compte propriétaire, texte PGN). Le profil `dev` ne la vide pas. |
| Destinataires | Toute personne qui peut joindre l'API : la liste des parties, avec leurs PGN, n'est protégée par aucune authentification propre à l'application. Sur un serveur, le proxy n'admet que les personnes qui ont un accès, et toutes voient les mêmes parties (ADR 0042). Le joueur qui conserve une partie peut télécharger son PGN sur son ordinateur. |
| Base légale | À décider. |
| Durée de conservation | À décider. Seul le propriétaire peut supprimer sa partie par l'application ; un PGN déjà téléchargé reste sur l'ordinateur. |
| Transferts hors UE | Aucun. |

**Point de vigilance.** La table `game` survit aux démarrages du profil `dev` : n'y saisir que des
noms fictifs tant que les questions ci-dessous ne sont pas tranchées. Les parties ne sont plus
partagées entre testeurs (fin de l'ADR 0042) ; une ouverture publique demande d'abord de freiner les
essais de connexion répétés.

## Traitement 4 — Comptes des utilisateurs

| Rubrique | Contenu |
|---|---|
| Finalité | Permettre à une personne invitée de se connecter. |
| Slices | *Create an account*, *Sign in and sign out*, *Renew a password* |
| Personnes concernées | Les personnes invitées par l'administrateur. |
| Données | Identifiant interne, nom d'utilisateur (un pseudonyme demandé, sans courriel), mot de passe haché. Le mot de passe n'est jamais conservé ni journalisé. |
| Stockage | PostgreSQL : table `account`. Le profil `dev` ne la vide pas. La sauvegarde de la base la contient. |
| Cookies | `JSESSIONID` (session, 12 heures sans requête au plus, en mémoire du serveur) et `XSRF-TOKEN` (protection CSRF). Tous deux nécessaires, sans suivi. |
| Destinataires | Chacun ne voit que son nom d'utilisateur. Qui administre le serveur peut lire toute la base. |
| Base légale | À décider. |
| Durée de conservation | À décider. Rien ne supprime un compte : à la demande, l'administrateur le supprime dans la base. |
| Transferts hors UE | Aucun. |

## Données qui ne sont pas des traitements de données personnelles

- **Référentiel des communes (INSEE)** et **base officielle des codes postaux (La Poste)** :
  données publiques, sans donnée personnelle.

## Mesures de sécurité en place

- Accès SQL par JDBC, sans ORM.
- Connexion obligatoire pour toute l'API (ADR 0047) : mot de passe haché, session côté serveur,
  cookie `HttpOnly` et `SameSite`, `Secure` derrière HTTPS, jeton CSRF. Les essais répétés ne sont
  pas encore freinés.
- Intégration continue avec des actions épinglées par empreinte, des permissions en lecture seule
  et sans conservation des identifiants Git.
- Identifiants de la base réservés au conteneur de développement local (`compose.yaml`).

- Application déployable (ADR 0041), pas encore en ligne : un nom et un mot de passe demandés par le
  proxy, HTTPS dès qu'un domaine est configuré (à vérifier sur le serveur), back-end et base non
  publiés.

- Sauvegarde quotidienne de la base (ADR 0043), prête mais pas encore active : export chiffré avant
  l'envoi, clé privée hors du serveur.

Pas encore en place : identification des utilisateurs par l'application, autorisations,
journalisation des accès.

## Hébergement

L'hébergeur envisagé est PulseHeberg, sur un serveur situé en France (ADR 0049) ; rien n'est commandé.
Le proxy ne tient pas de journal d'accès aujourd'hui. Tout journal contenant des adresses IP sera
décrit ici avant sa mise en place.

Les sauvegardes seront stockées chez Scaleway, à Paris, chiffrées : supprimées après 30 jours, leurs
anciennes versions 7 jours plus tard. Le service d'alerte healthchecks.io ne reçoit qu'un signal de
réussite ou d'échec, avec l'adresse du serveur ; aucune donnée de la base. Rien n'est souscrit.

## Questions à trancher avant la mise en production

1. Qui est responsable du traitement : chaque club, ou l'éditeur de Chess Manager ?
2. Où l'application sera-t-elle hébergée ? Un hébergement dans l'Union européenne évite les
   transferts hors UE.
3. **Les mineurs.** Une date de naissance ou une catégorie d'âge révélera l'âge des joueurs. Les
   données de mineurs font partie des critères de risque retenus par la CNIL : il faudra vérifier
   si une analyse d'impact (AIPD) est nécessaire avant de stocker ces données.
4. Quelles durées de conservation pour les prospects, les anciens membres et les partenaires ?
5. Comment une personne exerce-t-elle ses droits (accès, rectification, effacement, opposition) ?
6. Les données de référence issues du site de la FFE ne peuvent pas être reprises sans son
   autorisation écrite (droit des bases de données, distinct du RGPD).

## Références

- Guide RGPD du développeur, CNIL : <https://www.cnil.fr/fr/guide-rgpd-du-developpeur>
- Le registre des activités de traitement, CNIL : <https://www.cnil.fr/fr/RGPD-le-registre-des-activites-de-traitement>
