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
Le contexte Compétition (ADR 0027, proposé) a son propre traitement, le traitement 3, depuis que
*Record the results of a match* stocke, pour chaque échiquier d'une rencontre, le nom, l'identifiant
FFE et l'Elo des deux joueurs. Les récits de parties (*Tell the story of a game*) y ajouteront des
textes libres.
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
| Slices | *Register a new member*, *Consult the members of a club* ; *Record a person*, *Update a person*, *Register a prospect*, *Register a license*, *Register a partnership*, *Recognize an external player* (ces six cas d'usage n'existent qu'avec des fakes en mémoire) |
| Personnes concernées | Prospects, membres, partenaires ; probablement des mineurs. |
| Données | Prénom, nom, adresse électronique (facultative), identifiant FIDE, classement Elo et classement précédent, statut dans le club (prospect, membre, partenaire), identifiant FFE personnel, licence FFE par saison (type A ou B). |
| Stockage | PostgreSQL : tables `person`, `club_relationship` et `club_relationship_license`. Seules y sont écrites les données d'un membre inscrit par *Register a new member* : prénom, nom, identifiant FFE personnel, classement Elo (facultatif), titre FIDE (facultatif), club, type de licence par saison. Courriel et identifiant FIDE ne sont pas stockés. Les autres cas d'usage n'existent qu'avec des fakes en mémoire. |
| Destinataires | Toute personne qui peut joindre l'API : la liste des membres d'un club (prénom, nom, Elo, titre FIDE, identifiant FFE, licence) n'est protégée par aucune authentification. À décider avec le bounded context des droits et autorisations. |
| Base légale | À décider. Hypothèse : exécution du contrat d'adhésion pour un membre ; intérêt légitime ou consentement pour un prospect. |
| Durée de conservation | À décider, en particulier pour un prospect qui ne prend jamais de licence et pour un membre qui quitte le club. |
| Transferts hors UE | Aucun. |

**Point de vigilance.** Les membres d'un club sont probablement, pour une partie, des mineurs, et
leur liste est consultable sans authentification. Tant que les droits et autorisations n'existent
pas, la démonstration et le profil `dev` n'utilisent que des joueurs fictifs, et le profil `dev`
vide ces tables à chaque démarrage. Aucune donnée réelle ne doit y être saisie avant les décisions
des questions 1, 3, 4 et 5 ci-dessous.

## Traitement 3 — Résultats des rencontres par équipes

| Rubrique | Contenu |
|---|---|
| Finalité | Garder la mémoire sportive d'un club : qui a joué chaque échiquier d'une rencontre par équipes, avec quelle couleur, et comment la partie s'est terminée. Elle ne remplace pas le procès-verbal officiel, saisi sur le site de la FFE. |
| Slices | *Record the results of a match*. À venir : *Consult a match* (affichage), *Tell the story of a game* (récit, PGN et FEN facultatifs, d'un joueur), *Write the report of a match* (récit d'un club) : ces deux dernières stockeront des textes libres et compléteront ce traitement. |
| Personnes concernées | Les joueurs alignés dans une rencontre : des membres licenciés d'un club, probablement des mineurs pour une partie d'entre eux. |
| Données | Pour chaque échiquier d'une rencontre : l'identifiant FFE, le nom (prénom puis nom) et l'Elo, s'il y en a un, de chacun des deux joueurs, tels qu'ils étaient le jour de la saisie, et le résultat de la partie. Les équipes, les rencontres, les rondes et les dates ne portent que des identifiants de club : ce ne sont pas des données personnelles. |
| Stockage | PostgreSQL : table `competition_match_board`, copie (instantané) de ce que Gestion de club donne au moment de la saisie. Aucune clé vers `person` : le nom et l'Elo stockés ne suivent pas les changements de la fiche du membre. Les tables `competition`, `competition_team` et `competition_match` ne contiennent aucune donnée personnelle. |
| Destinataires | Aucune consultation n'existe encore : le calendrier d'une compétition ne montre que des noms de club. *Consult a match* montrera le nom et l'Elo des joueurs à toute personne qui peut joindre l'API, sans authentification. À décider avec le bounded context des droits et autorisations. |
| Base légale | À décider. Hypothèse : intérêt légitime du club à garder la mémoire de ses rencontres. |
| Durée de conservation | À décider : tant que le club existe ? Jusqu'à la sortie du joueur du club ? |
| Transferts hors UE | Aucun. |

**Point de vigilance.** Le nom et l'Elo sont figés dans une copie : une demande de rectification ou
d'effacement faite auprès de Gestion de club ne les atteint pas (question 7 ci-dessous). Comme pour le
traitement 2, le profil `dev` n'utilise que des joueurs fictifs et vide ces tables à chaque
démarrage ; aucune donnée réelle ne doit y être saisie avant les décisions des questions 1, 3, 4, 5 et 7.

## Données qui ne sont pas des traitements de données personnelles

- **Référentiel des communes (INSEE)** et **base officielle des codes postaux (La Poste)** :
  données publiques, sans donnée personnelle.

## Mesures de sécurité en place

- Accès SQL par JDBC, sans ORM.
- Intégration continue avec des actions épinglées par empreinte, des permissions en lecture seule
  et sans conservation des identifiants Git.
- Identifiants de la base réservés au conteneur de développement local (`compose.yaml`).

Pas encore en place : authentification, autorisations, chiffrement en transit, journalisation des
accès. Ces mesures relèvent du bounded context des droits et autorisations et du déploiement.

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
7. Que deviennent le nom et l'Elo figés dans les résultats d'une rencontre quand un joueur demande
   la rectification ou l'effacement de ses données ? Garder une copie à l'identique, la rectifier ou
   l'anonymiser change ce que la slice doit faire.

## Références

- Guide RGPD du développeur, CNIL : <https://www.cnil.fr/fr/guide-rgpd-du-developpeur>
- Le registre des activités de traitement, CNIL : <https://www.cnil.fr/fr/RGPD-le-registre-des-activites-de-traitement>
