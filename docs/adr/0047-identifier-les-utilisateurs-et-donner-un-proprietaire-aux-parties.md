# 47. Identifier les utilisateurs et donner un propriétaire à chaque partie

Date : 2027-01-01

## Statut

Acceptée. Elle remplace [0019](0019-authentification-differee.md) et le choix
« aucun propriétaire » de [0034](0034-conserver-les-parties-en-base.md). Elle mettra fin à
[0042](0042-partager-temporairement-un-espace-entre-beta-testeurs.md) quand l'isolation sera livrée.

## Contexte

Chaque utilisateur doit s'identifier et ne lire, écrire, supprimer et rechercher que ses propres
parties, y compris en appelant l'API directement. Les comptes des quelques bêta-testeurs sont créés à
la main. Il n'y a ni inscription, ni rôle, ni partage.

L'utilisateur n'est pas un joueur : on conserve des parties de grands maîtres sans y avoir joué.
Aujourd'hui la table `game` n'a pas de propriétaire et toutes les opérations du port `KeptGames`
portent sur toutes les parties.

## Décision

**Un bounded context `accounts`, pour les utilisateurs et l'authentification.** Il porte les comptes
(identifiant de connexion, mot de passe haché, identifiant stable) et la session, avec son langage, ses
slices et ses ports, comme les autres contextes. Son domaine reste minimal : ni rôle ni droit tant
qu'aucune règle ne les demande. La configuration de sécurité est dans `infrastructure`.

| Terme | Sens |
|---|---|
| Compte | de quoi se connecter, dans `accounts` |
| Utilisateur | la personne qui se connecte |
| Propriétaire | l'utilisateur qui a conservé la partie, dans `chessmoves` |
| Joueur | le nom des Blancs ou des Noirs dans le PGN, sans lien avec un compte |

**Le propriétaire dans `chessmoves`.**

- `chessmoves.domain.OwnerId`. `Game`, qui applique les règles des coups, ne le porte pas.
- Toutes les opérations de `KeptGames` et des cas d'usage qui touchent une partie conservée exigent
  un `OwnerId` : il n'existe aucune opération sur toutes les parties.
- L'adaptateur REST le construit à partir du `java.security.Principal` de la session, jamais d'une
  donnée envoyée par le client. `chessmoves` ne dépend ni de `accounts` ni de Spring Security.
- La partie d'un autre est introuvable, exactement comme une partie qui n'existe pas.

**Les mécanismes standards de Spring Security.**

- Session côté serveur, en mémoire, cookie `HttpOnly` et `SameSite`, `Secure` en déploiement ;
  protection CSRF. Pas de JWT.
- Connexion et déconnexion sous `/api`. Toute route de l'API exige une session.
- Mot de passe haché par le `DelegatingPasswordEncoder`.
- Un compte est créé ou son mot de passe renouvelé par une commande du back-end, qui tire le mot de
  passe, l'affiche une fois et n'en garde que le haché. Aucun mot de passe dans Git.

**Migration sans perte.** Une migration ajoute la table des comptes et une colonne `owner_id`
facultative. Une partie sans propriétaire est conservée mais invisible. Après création du compte du
porteur du projet, un script, lancé une fois, lui rattache les parties sans propriétaire. La base est
sauvegardée avant, et les parties sont comptées avant et après. Une migration ultérieure rendra la
colonne obligatoire.

**Clubs et compétitions.** Ils restent communs aux utilisateurs connectés, avec des données fictives.
Ils seront fermés dans l'application déployée avant toute mise en ligne.

**Avant toute mise en ligne.** Les essais de connexion répétés sont freinés ; le mot de passe du proxy
(ADR [0041](0041-heberger-chess-manager-sur-un-serveur-prive.md)) n'est retiré qu'après.

## Conséquences

- ArchUnit vérifie que `accounts` et les trois contextes ne dépendent pas les uns des autres, et que
  seuls `accounts` et `infrastructure` dépendent de Spring Security.
- Le filtre par propriétaire est prouvé par des tests à deux utilisateurs : persistance, cas d'usage,
  API. La signature du port évite l'oubli du paramètre, pas un filtre SQL faux.
- Le contrat, les tests de bout en bout et `deploy/check.sh` doivent se connecter.
- Un redémarrage déconnecte tout le monde.
- Le registre des traitements décrit les comptes. Qui administre le serveur peut lire toute la base.

## Options écartées

- **Un simple module technique, sans contexte** : la gestion des utilisateurs a son propre langage et
  recevra ses propres règles.
- **Un IAM complet avec rôles et droits** : aucun besoin constaté.
- **Keycloak, connexion Google ou Facebook** : un serveur ou un tiers de plus pour quelques comptes.
- **JWT** : la révocation et le stockage côté navigateur à gérer, pour une seule application.
- **Propriétaire envoyé par le client**, même vérifié : le serveur le connaît déjà.
- **Filtre global implicite** (variable de session, sécurité au niveau des lignes) : l'isolation ne
  se lirait plus dans le code ni dans ses tests.
- **Réponse « interdit » pour la partie d'un autre** : elle révélerait que la partie existe.
