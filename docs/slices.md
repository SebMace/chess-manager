# Backlog des vertical slices

Ce backlog ordonne les capacités métier de Chess Manager (voir `AGENTS.md` §6.1). Une slice est un
cas d'usage métier, livré de bout en bout. Elle porte le nom de son cas d'usage, le même partout :
backlog, package, classe, `.feature`. Un nouveau champ ou une nouvelle règle sur un cas d'usage
existant est une évolution de cette slice, pas une nouvelle slice.

Statuts :

- **livrée** : de l'acceptation à l'écran, en passant par la persistance et REST quand la slice
  en a besoin ;
- **cas d'usage seulement** : le cas d'usage existe, avec des fakes en mémoire, sans persistance,
  ni REST, ni écran ;
- **prochaine** : la slice à démarrer ;
- **à venir**.

Seule la prochaine slice est détaillée ; les autres le seront quand on les démarrera.

## Priorité : des utilisateurs et des parties privées

Depuis le 1er janvier 2027, la mise en ligne est reportée (ADR 0046) et la priorité est que chaque
utilisateur retrouve ses parties, et elles seules (ADR 0047), avec un bounded context
`accounts` pour les utilisateurs et l'authentification. Un compte peut être créé et il faut se
connecter pour accéder à l'application ; chacun ne voit et ne change que ses parties.

Une pull request à la fois, sauf pendant une session parallèle des agents (`AGENTS.md` §18). L'agent est
celui de l'ADR 0039, coordonné par l'architecte (ADR 0052).

| # | Slice | Démontre | État |
|---|---|---|---|
| 0 | Terminer le travail en cours (reprendre un coup à la saisie, guide de mise en ligne) et publier les ADR 0046 et 0047 | une base propre | livrée |
| 1 | *Create an account* (`accounts.createaccount`) | un compte est créé à la main, sans mot de passe conservé | livrée |
| 2 | *Sign in and sign out* (`accounts.signin`) | rien n'est accessible sans se connecter ; l'utilisateur est affiché | livrée |
| 2b | *Renew a password* (`accounts.renewpassword`) | un mot de passe perdu se remplace, sans changer de compte | livrée |
| 3 | Évolution de *Keep a game*, *Replay a kept game*, *Delete a kept game*, *Add a variation to a game*, *Comment a move*, *Judge a move* : chacun ses parties | personne ne voit ni ne change les parties d'un autre | livrée |
| 4 | Évolution de *Sign in and sign out* : session expirée pendant une saisie | on se reconnecte sans perdre ses coups | à venir |
| 5 | *Keep a game from its PGN* | ses parties existantes entrent dans son espace | à venir |
| 6 | *Find the kept games reaching a position* | la recherche ne porte que sur ses parties | à venir |

La slice 2 a livré l'API protégée et l'écran ensemble, les parties restant communes. La slice 3 a livré
l'isolation **en une seule pull request**, avec la migration et le rattachement des parties déjà
conservées : jamais d'isolation partielle sur `main`.

**Slice 1, *Create an account* (livrée).** L'administrateur crée le compte d'une personne qu'il
invite, par une commande du back-end (README, *Accounts*). Le mot de passe est tiré au hasard,
affiché une fois, et seul son haché est conservé (`{bcrypt}`). L'identifiant est un pseudonyme fait
de lettres sans accent, chiffres, « . », « _ » ou « - », sans égard aux majuscules, et unique.

Couches : scénarios, cas d'usage, domaine, persistance (table `account`, migration V18) et commande.
Ni REST, ni contrat, ni écran : la slice n'en a pas besoin.

**Slice 2b, *Renew a password* (livrée).** Par une commande du back-end, l'administrateur tire un
nouveau mot de passe pour un compte existant (ADR 0047). Le compte garde son identifiant : ce qui
lui sera rattaché le reste. Une session déjà ouverte reste ouverte jusqu'à son expiration ou au
redémarrage du serveur. Couches : scénarios, cas d'usage, domaine, persistance et commande, sans
migration, REST ni écran.

**Slice 2, *Sign in and sign out* (livrée).** Toute route de l'API demande une session, et les écrans
ne montrent que la connexion à qui n'est pas connecté ; l'adresse demandée s'affiche après la
connexion. La session vit en mémoire du serveur : elle finit après 12 heures sans requête (valeur
provisoire) et à chaque redémarrage. Couches : adaptateurs de Spring Security et REST, contrat,
écran, déploiement. Ni domaine, ni cas d'usage nouveau, ni migration, ni scénario Cucumber : le
comportement est vérifié au niveau HTTP (`infrastructure.SignInTests`) et à l'écran.

Restent : les essais répétés ne sont pas freinés ; une session perdue pendant une saisie ramène à la
connexion et **les coups non conservés sont perdus** (slice 4).

**Exemples de la slice 3.**

> **Étant donné** une partie conservée par Sébastien
> **Quand** un autre utilisateur consulte ses parties
> **Alors** cette partie n'y figure pas
>
> **Quand** cet autre utilisateur cherche à la revoir ou à y proposer une variante
> **Alors** elle est introuvable pour lui
>
> **Quand** cet autre utilisateur cherche à la supprimer ou à la réécrire
> **Alors** Sébastien la retrouve intacte
>
> **Quand** Sébastien se connecte à nouveau
> **Alors** il retrouve sa partie

Couches de la slice 3 : scénarios, cas d'usage, `OwnerId`, port, persistance (migration V19, colonne
`owner_id` facultative), REST (le propriétaire vient de la session, jamais de la requête), contrat,
écran « partie consultée » et script de rattachement. Reste : rendre `owner_id` obligatoire par une
migration ultérieure (ADR 0047).

**Avant toute mise en ligne**, quand elle reprendra : freiner les essais de connexion répétés, fermer
les clubs et les compétitions dans l'application déployée, puis retirer le mot de passe du proxy.

Questions ouvertes :

- quelles fonctionnalités sont à consolider avant les bêta-testeurs ?
- décidé pour l'instant : le nom d'utilisateur est un pseudonyme, qui refuse « @ » ; passer au
  courriel changerait la règle, pas la base ;
- décidé pour l'instant : deux comptes, celui du porteur du projet et celui d'un utilisateur, bêta-testeur.
  Celui du porteur du projet est dit « admin », sans aucun droit de plus que l'autre. Le code
  ne connaît aucun rôle (ADR 0047) : la mention n'est écrite que dans ce backlog ;
- décidé pour un premier temps : le porteur du projet fixe le nom d'utilisateur et le mot de passe de
  cet utilisateur, qui ne peut pas les changer ; aucune slice ne lui proposera de le faire. Le porteur
  du projet doit pouvoir se connecter avec ce compte (slice 2) : il conserve pour cela le mot de passe
  que la commande affiche une fois. Aujourd'hui ce mot de passe est tiré au hasard (ADR 0047) : le choisir
  soi-même demanderait de modifier cette décision ;
- les parties conservées avant les comptes sont rattachées au porteur du projet (ADR 0047), par `deploy/attach-games.sh`, à lancer une fois sur chaque base.

## Terminer une partie sur son propre écran

Demandé le 1er janvier 2027, **avant les comptes**. C'est une évolution de *Keep a game* : saisir les
noms sous l'échiquier se voit mal.

> **Étant donné** une partie en cours de saisie
> **Quand** elle se termine, par un mat ou parce que les joueurs l'arrêtent
> **Alors** celui qui la saisit indique, à part de l'échiquier, le résultat, les joueurs, puis la conserve
>
> **Quand** il la sauvegarde provisoirement
> **Alors** il peut nommer les joueurs, sans résultat, puis reprendre sa saisie
>
> **Quand** il l'a arrêtée par erreur
> **Alors** il revient à sa saisie, sans avoir perdu de coup

Pour chaque joueur : prénom et nom obligatoires, Elo facultatif. « Ne pas nommer ce joueur » l'écrit
« NN », sans prénom, nom ni Elo, par respect de sa vie privée ; un joueur inconnu d'une ancienne partie
reste « ? ».

> **Étant donné** une partie sauvegardée provisoirement avec ses joueurs
> **Quand** celui qui la saisit la termine
> **Alors** il n'indique plus que le résultat
>
> **Quand** il cherche à nommer d'autres joueurs
> **Alors** les joueurs enregistrés ne changent pas ; seul l'administrateur les corrigera (à venir)

| Étape | Démontre | État |
|---|---|---|
| 1 | la fin de partie et la sauvegarde provisoire ont leur écran | livrée |
| 2 | prénom, nom, Elo facultatif, joueur non nommé, joueurs définitifs | livrée |

Hors de cette évolution : la liste des joueurs et le choix d'une compétition.

## Administrateur et base des joueurs (à venir, non planifié)

Signalé le 1er janvier 2027, à détailler plus tard :

- un administrateur verra les parties enregistrées et corrigera les noms ;
- la base des joueurs sera gérée ensuite ; un joueur y portera son identifiant FIDE et son Elo ;
- une partie importée d'un PGN pourra nommer des pseudos ; l'application ne dira jamais quel joueur se
  cache derrière un pseudo.
- un joueur pourra donner lui-même son pseudo Lichess ou chess.com, seulement s'il le veut ; sans son
  accord, aucun lien n'est fait. Qui verra ce lien reste à décider.
- les parties sous pseudo, le plus souvent venues de Lichess, n'entrent pas dans la gestion des
  compétitions FFE.
- le nombre de parties importées de Lichess sera limité ; la limite, et si elle vaut par utilisateur,
  restent à décider.

## MVP des parties (livré)

Depuis le 26 décembre 2026, la priorité a été de lire et d'écrire des parties sur un échiquier (ADR
0032), précisée le 29 décembre par un MVP (ADR 0038) :

| Capacité du MVP | Slice | État |
|---|---|---|
| Saisir une partie | *Enter a game move by move* | livrée |
| La conserver | *Keep a game* | livrée |
| Afficher la liste des parties | *Replay a kept game* | livrée |
| Consulter et rejouer une partie | *Replay a kept game*, *Replay a game from its PGN* | livrée |
| Télécharger ou copier son PGN | *Keep a game*, *Replay a game from its PGN* | livrée |
| Supprimer une partie | *Delete a kept game* | livrée |

Le MVP ne dépend d'aucun club, de la FFE ni de Lichess. La vie des clubs reste la vision à long
terme.

### Mise en ligne (reprise)

Suspendue le 1er janvier 2027 (ADR 0046), reprise le 2 janvier (ADR 0050). L'application est emballée
pour un serveur, vérifiée en CI, et le guide est dans `docs/mise-en-ligne.md`. Ordre : fermer les
clubs et compétitions (étape 12a), freiner les essais de connexion (étape 12), puis mettre en ligne
(étape 9).

| # | Étape | Démontre | État |
|---|---|---|---|
| 1-2 | Ce backlog, puis l'hébergement (PR #42 et #43, ADR 0041) | où et comment l'application tourne | livrées |
| 3-4b | Servir le front sous un chemin, emballer, réserver l'accès (PR #46 à #48) | l'application tourne derrière un mot de passe | livrées, à essayer sur le serveur |
| 4c | Durcir la bêta privée (PR #49) | le déploiement vérifié en CI | livrée |
| 5 | Sauvegarder chaque jour, chiffré, hors du serveur, et restaurer (ADR 0043) | une restauration réussie | livrée (PR #50) ; à essayer avec Scaleway |
| 6 | Corriger le commentaire « ; » qui tronque une partie (PR #44) | tous les coups sont lus | livrée |
| 7 | Limiter l'application locale à l'ordinateur lui-même | rien d'ouvert au réseau local | livrée |
| 8 | Servir Chess Manager sur `chess.sebastienmace.fr`, avec son ADR | `sebastienmace.fr` reste libre pour le blog | livrée (ADR 0044) |
| 8b | Installer le serveur en une commande, avec le guide `docs/mise-en-ligne.md` | un serveur neuf sert l'application en HTTPS | livrée |
| 9 | Mettre en ligne, avec l'accord du porteur du projet | une partie saisie à distance | à faire |
| 10 | Utilisateurs et propriété des parties | chacun retrouve ses parties | devenue la priorité, voir plus haut |
| 11 | Déployer depuis GitHub Actions vers le serveur | une mise en production validée à la main, et réversible | suspendue |
| 12a | Fermer les clubs et compétitions dans l'application déployée | en ligne, seules les parties sont proposées | livrée |
| 12 | Protéger la connexion contre les essais répétés | des essais répétés sont freinés | livrée (ADR 0051) |

Pour l'étape 11 : lancement validé à la main depuis `main`, secrets réservés à l'environnement de
production, sauvegarde avant chaque déploiement, retour à la version précédente. Flyway ne défait pas
une migration : chacune doit rester compatible avec la version précédente du code.

La démonstration hébergée ne contient que des données fictives (ADR 0042). Les parties personnelles
du porteur du projet restent sur son ordinateur.

WordPress viendra à la racine de `sebastienmace.fr`, avec le même Caddy, quand le porteur du projet le
décidera.

Les slices des parties sont découpées dans la section *ChessMoves*. La section suivante est
l'historique d'une priorité plus ancienne.

## Priorité précédente : la vie du club et les compétitions

Depuis le 23 octobre 2026, Chess Manager est d'abord un outil pour la vie d'un club (ADR 0028).
Ses deux domaines sont la gestion de club (clubs, personnes, licences, horaires d'ouverture,
imports FFE) et les compétitions par équipes, à commencer par la Nationale 4 du Loiret (voir plus
bas). Chaque nouvelle slice passe d'abord au crible YAGNI.

La gestion de club n'est pas en pause : *Register a new member* et *Consult the members of a
club* ont été menées jusqu'à l'écran, avant de présenter l'application au président et au
secrétaire d'un club.

**Chess Decision** n'est plus le produit phare (ADR 0028). Décidé le 2 octobre 2026 (ADR 0020),
c'était un outil personnel de progression : le joueur soumet une position, éventuellement des
thèmes, son analyse, ses coups candidats et son plan, et l'outil confronte ce raisonnement aux
ressources concrètes de la position. Aucun code n'existe et aucune slice n'est planifiée. S'il
reprend, ses principes restent :

- les thèmes sont des hypothèses ou des objectifs d'apprentissage, jamais des vérités ; les
  déséquilibres de Silman peuvent inspirer, sans devenir une grille obligatoire, et aucun contenu
  de Silman n'est inventé ;
- le domaine, le moteur, le LLM et un éventuel serveur MCP restent quatre responsabilités
  distinctes ;
- pas d'infrastructure, MCP compris, avant un premier usage utile identifié ;
- faire de Chess Decision un bounded context distinct reste une proposition, à valider.

## Slices existantes

| Slice | Package | Statut | Dépend de |
|---|---|---|---|
| Create a club | `createclub` | livrée | — |
| Find the communes of a committee | `communesofcommittee` | livrée | — |
| Consult the clubs of a committee | `clubsofcommittee` | livrée | Create a club |
| Define the opening hours of a club | `defineopeninghours` | livrée | Create a club |
| Consult the opening hours of a club | `openinghoursofclub` | livrée | Define the opening hours of a club |
| Record a person | `recordperson` | cas d'usage seulement | — |
| Update a person | `updateperson` | cas d'usage seulement | Record a person |
| Register a prospect | `registerprospect` | livrée | Create a club |
| Consult the prospects of a club | `prospectsofclub` | livrée | Register a prospect |
| Register a license | `registerlicense` | cas d'usage seulement | Create a club |
| Register a new member | `registermember` | livrée | Create a club |
| Consult the members of a club | `membersofclub` | livrée | Register a new member |
| Register a partnership | `registerpartnership` | cas d'usage seulement | Create a club |
| Recognize an external player | `isexternalplayer` | cas d'usage seulement | Register a license |
| Find the towns of a postcode | `townsofpostcode` | livrée | — |
| Find the postcodes of a town | `postcodesoftown` | livrée | — |
| Find the towns of a commune | `townsofcommune` | livrée | — |

Évolutions de *Create a club* : comité départemental, identifiant FFE, commune, siège social,
salle de jeu, localité et code postal proposés à partir de la commune choisie.

Évolution de *Consult the clubs of a committee* : chaque club porte son identifiant, pour mener
à ses horaires d'ouverture.

Les règles des horaires d'ouverture (sessions, activités, lieu, remplacement) sont décrites dans
le README. Club Management enregistre lui-même les sessions derrière son port `ClubCalendar` :
Craft Calendar sera extrait quand un exemple réclamera un vrai comportement de calendrier.

Durcissement de l'aide à la saisie des adresses (*Find the towns of a postcode*, *Find the
postcodes of a town*, *Find the towns of a commune*), sans nouvelle capacité :

- une recherche ne sert que si la saisie qui l'a lancée est toujours celle de l'adresse : une
  réponse tardive pour un code postal, une localité ou une commune remplacés, effacés ou
  désélectionnés entre-temps ne change plus l'adresse ni ses suggestions, même quand elle échoue ;
- une suggestion disparaît dès que change ce pour quoi elle a été trouvée, que l'administrateur
  l'ait modifié ou que le changement de commune l'ait remis à blanc ;
- une localité unique ne remplace plus une localité que l'administrateur a saisie pendant la
  recherche ;
- les recherches en cours sont abandonnées quand l'adresse ou le formulaire ne sont plus affichés.

### Register a new member et Consult the members of a club

Une seule page d'écran, `/clubs/:id/members`, porte les deux slices : la liste des membres du club
et le formulaire d'inscription. Les exemples utilisent des joueurs fictifs.

*Register a new member*

- **Intention** : l'administrateur inscrit comme membre d'un club un joueur licencié que
  l'application ne connaît pas encore, avec son prénom, son nom, son identifiant FFE et le type
  de sa licence pour la saison. Par exemple Camille Martin, K58213, licence A, U.S. Orléans.Echecs,
  2026-2027.
- **Invariant** : une personne connue comme licenciée FFE possède nécessairement un identifiant
  FFE personnel et stable, et elle est membre, pour la saison de sa licence, du club dans lequel
  elle a été inscrite.
- **Décisions** :
  - l'identifiant FFE appartient à la personne, pas à la licence : il vient avec la première
    licence A ou B et ne change plus ; `FfeLicense` a été supprimée, la relation au club ne garde
    que le type de licence par saison ;
  - le domaine crée les deux agrégats cohérents (`Person.licensedPlayer`, puis
    `ClubRelationship.membershipOf`) ; le cas d'usage `RegisterNewMember` les enregistre ;
  - le joueur est retrouvé par son identité, jamais par son nom ;
  - un renouvellement se fait dans le même club ; une licence prise dans un autre club est une
    mutation, pas un renouvellement ;
  - la personne et sa relation s'enregistrent ensemble, ou pas du tout : le cas d'usage s'exécute
    dans une transaction posée par `infrastructure` (`TransactionalRegisterNewMember`), pour qu'il
    reste sans Spring ;
  - PostgreSQL stocke la personne (`person`, avec un identifiant FFE unique) et la relation
    (`club_relationship` et `club_relationship_license`, migrations V10 et V11) ; une relation est
    relue en rejouant ses licences et son statut par les opérations du domaine, sans constructeur
    taillé pour la base ;
  - la saison courante est une constante, 2026-2027, dans `ClubConfiguration` : la rentrée n'a pas
    de jour fixe, on ne la calcule pas à partir de la date ;
  - la réponse du back-end n'a pas de `Location` : aucune route ne la servirait ;
  - le classement Elo du joueur est facultatif : un joueur non classé peut être inscrit, ce qui n'est
    pas la même chose qu'un joueur classé à zéro. Le domaine le construit par une fabrique nommée,
    `Person.ratedLicensedPlayer`, plutôt que par un setter ; un Elo négatif est refusé (400) ;
  - `person.elo` est une colonne facultative (migration V12).
- **Couches** : acceptation, cas d'usage, persistance, REST, contrat et écran.

*Consult the members of a club*

- **Intention** : l'administrateur voit les membres d'un club pour la saison courante, avec leur
  nom, leur prénom, leur Elo, leur identifiant FFE et leur licence, triés par nom puis par prénom.
  Un joueur non classé affiche « NC ». Un joueur titré porte son titre FIDE en badge à côté de son nom.
- **Décisions** :
  - une requête dédiée, derrière le port de lecture `ClubMembers`, joint la personne et sa relation
    avec le club : aucun agrégat ne porte cette liste ;
  - un joueur dont la licence ne date que d'une saison passée n'est pas listé ;
  - ni recherche, ni pagination, ni filtre tant qu'aucun besoin réel n'est constaté.
- **Couches** : cas d'usage, persistance, REST, contrat et écran ; la lecture n'a pas de scénario
  d'acceptation, les tests de bout en bout la couvrent.

*Questions ouvertes*, constatées en livrant ces deux slices :

- **un joueur déjà connu** : livré. Un identifiant FFE déjà enregistré est refusé, que le joueur soit dans
  ce club ou dans un autre (409, « Un joueur est déjà inscrit avec l'identifiant FFE… »), sans rien
  changer à sa fiche ni dire où il est inscrit. Rattacher le joueur à un autre club est une mutation,
  qui n'a pas encore d'opération ;
- **un club inconnu** (404) et **un prénom ou un nom vide** (400) : livrés, refusés avant tout
  enregistrement ;
- **identifiant FIDE** : `JdbcPersonRepository` ne le stocke pas et une `Person` qui le porte le perd en
  silence. Refuser explicitement, ou ajouter la colonne quand un cas d'usage l'écrira ? Le classement
  Elo est stocké depuis la migration V12, le courriel depuis la migration V24 ;
- **titre FIDE** : livré, en mention facultative affichée en badge à côté du nom, sans colonne
  dans le tableau des membres. Valeurs CM, MF, MI et GMI (`person.fide_title`, migration V13) ; un
  titre inconnu est refusé (400). Les équivalents féminins (GMF, MIF, MFF, CMF) ne sont pas modélisés ;
- **niveaux d'arbitre** : pas construits. Les titres d'arbitre de la FFE changent depuis la saison
  2026-2027 (réforme de la DNA : les anciens titres sont valables jusqu'au 31 août 2026). Les
  sources lisibles annoncent AFJ, AFM, AFC et AFO, l'ancien AFC devenant AFM (qui arbitre les
  interclubs), mais la liste officielle est dans des PDF que je n'ai pas pu lire. Les titres AF1 à
  AF4 que j'avais relevés dans un premier temps sont périmés. À confirmer avec le document « Parcours
  arbitre » de la DNA avant de modéliser ;
- **niveaux d'animateur** : pas construits, la terminologie n'est pas fixée. L'Institut National de
  Formation de la FFE liste le DAFFE parmi ses formations, une présentation de la FFE parle de
  brevets fédéraux BF1, BF2 et BF3, et les anciens diplômes sont DIFFE, DAFFE 1, DAFFE 2 et DEFFE.
  À choisir par le club ;
- **`save` fait un `INSERT`** : enregistrer deux fois la même personne ou la même relation échoue
  sur PostgreSQL, alors que le fake en mémoire remplace ;
- **`ClubRelationshipRepository`** : `findByPerson` et `delete` lèvent une
  `UnsupportedOperationException` sur PostgreSQL, aucun cas d'usage branché ne s'en sert. Le port
  est plus large que ce que ces slices utilisent ;
- la mutation n'a pas encore d'opération propre.

### Register a prospect et Consult the prospects of a club

Une seule page d'écran, `/clubs/:id/prospects`, porte les deux slices, comme pour les membres.

- **Intention** : l'administrateur inscrit une personne intéressée par le club et qui n'a pas de
  licence, avec son prénom, son nom et, si elle le donne, son courriel. Il voit ensuite les prospects
  du club, triés par nom puis par prénom.
- **Règles** : celles du README (« Relationship and affiliation rules ») et de
  `club_relationships.feature`, écrites par le Product Owner. Une personne licenciée pour la saison
  n'est prospect d'aucun club ; une personne sans licence peut l'être de plusieurs.
- **Décisions** :
  - un prénom et un nom sont obligatoires pour toute `Person`, donc aussi pour un membre ;
  - le courriel est absent ou rempli, jamais vide ; son format n'est pas contrôlé par le serveur ;
  - un club inconnu est refusé (`UnknownClub`, réponse 404) ;
  - le courriel est une colonne facultative (migration V24), acceptée par le Product Owner ;
  - la liste d'un club ne montre que ses prospects. C'est un défaut retenu faute de règle, et un filtre,
    pas un droit d'accès : l'application n'a pas encore de rôles ;
  - aucun événement métier : personne ne réagirait à l'inscription d'un prospect.
- **Couches** : acceptation (inscription), cas d'usage, persistance, REST, contrat et écran ; les tests
  de bout en bout couvrent la lecture.
- **Limites connues** :
  - inscrire un prospect par le formulaire des membres crée une seconde personne, et la première reste
    prospect : la première licence d'un prospect est la prochaine slice ;
  - inscrire une personne déjà connue comme prospect d'un second club n'a ni REST ni écran ;
  - `Person.registeredLicensedPlayer` ne porte pas de courriel : la première licence devra le garder.
- **À décider avant toute donnée réelle** : la durée de conservation et le cas des mineurs
  (`docs/registre-des-traitements.md`).

### Amélioration technique : vérifier l'adresse exacte des adaptateurs HTTP (à venir)

Constat du 2 janvier 2027 : quand l'adresse d'une requête vient d'un état du fournisseur
(`fromProviderState`), le test de contrat reste vert même si l'adaptateur appelle une mauvaise adresse.
`HttpProspects` a ainsi appelé `/members` au lieu de `/prospects` sans que le contrat le voie ; seul le
test de l'écran l'a montré.

Règle proposée par l'architecte : un adaptateur dont l'adresse vient d'un état du fournisseur a aussi un
test qui vérifie son adresse exacte. À appliquer aux adaptateurs existants concernés.

### Leçon YAGNI : l'aide à la saisie des adresses

L'aide à la saisie des adresses et son durcissement sont gardés tels quels. Le principe YAGNI
aurait pourtant dû être appliqué, et il le sera à l'avenir :

- **un geste rare** : on ne crée un club qu'une fois, et c'est un administrateur qui le fait ;
  saisir deux adresses à la main ne justifiait pas trois recherches ;
- **un seul sens suffisait** : la commune est déjà choisie, et le siège d'un club est presque
  toujours dans sa commune ; *Find the towns of a commune* couvrait le cas courant. *Find the
  postcodes of a town* est venue par symétrie, et c'est la plus coûteuse (mise à la norme de
  La Poste, homonymes) ;
- **des règles pour des cas que personne n'a signalés** : garder ce qui a été proposé par la
  commune, remettre les adresses à blanc quand elle change, garder la saisie au premier choix ;
- **un durcissement sans bug constaté** : les réponses tardives étaient une course théorique,
  alors que le back-end répond en quelques millisecondes depuis la mémoire ; s'en protéger a
  demandé 21 tests et fait passer l'adresse dans un `WritableSignal` plutôt qu'un `model()` ;
- **une justification par l'avenir** : « plus tard lieu d'une session » justifiait la
  généralité par une fonctionnalité qui n'existe pas.

À l'avenir, avant chaque slice, évolution ou correctif, on se demande si le besoin est réel
aujourd'hui et quelle est l'option la plus simple, jusqu'à « ne rien faire ». Ces signaux
imposent la question : un geste rare, la symétrie « pour être complet », un « plus tard » dans
une justification, un correctif sans bug observé, des cas limites qui s'enchaînent sur une même
fonctionnalité. Tant qu'aucun besoin réel n'est constaté, l'aide à la saisie des adresses ne reçoit
plus de durcissement ni de cas limite, et ses questions ouvertes attendent.

## Slices à venir

*Move the registered office of a club* est écartée (YAGNI : un déménagement de siège est un
geste rare). *Register a new member* et *Consult the members of a club* sont livrées : voir plus
haut.

- Évolutions prévues de *Create a club* : revenir à la liste après la création, pré-remplir le
  comité à partir du département consulté.
- Évolutions possibles de *Define the opening hours of a club*, à passer au crible YAGNI : refuser
  un club non géré par l'application ou inconnu ; décider si une session peut franchir minuit ;
  présenter les sessions du lundi au dimanche ; afficher le nom du club sur l'écran des horaires.
- Retrait envisagé du siège social de *Create a club*, à décider plus tard : il est saisi et
  stocké mais aucun cas d'usage ne le lit ; il sert seulement de raccourci pour la salle de jeu,
  et il figure déjà sur le site de la FFE. C'est souvent le domicile d'un dirigeant : ne pas le
  collecter respecte la minimisation des données du RGPD (voir `docs/registre-des-traitements.md`).
  Il reviendra quand un cas d'usage le demandera, par exemple les reçus fiscaux du back-office du
  club.
- Reporté : saisons, vacances scolaires, abonnement depuis un agenda externe.
- Prochaine slice proposée : la première licence d'un prospect, par *Register a license* jusqu'à l'écran.
  Elle demande `findByPerson`, `delete` et un `save` qui met à jour dans les adaptateurs PostgreSQL.

### Find the towns of a commune

- **Intention** : quand l'administrateur choisit la commune d'un club, l'application propose
  par défaut sa localité postale, et ses codes postaux, pour le siège social et la salle de jeu.
  Par exemple Olivet (45232) → OLIVET, 45160 ; Colmars (04061) → COLMARS LES ALPES, 04370.
- **Décisions** :
  - la localité est trouvée par le code INSEE de la commune dans la base La Poste, pas par son
    nom : pas d'homonyme (Olivet de la Mayenne) et la localité est celle de La Poste, même quand
    elle diffère du nom de la commune ;
  - une commune peut avoir plusieurs localités postales (44 cas, surtout en Polynésie) ;
  - à l'écran, quand la commune choisie change, la localité et le code postal du siège social et
    de la salle de jeu sont remis à blanc, puis la nouvelle commune propose les siens ; au premier
    choix d'une commune, une localité ou un code postal déjà saisis sont gardés. Plusieurs codes
    postaux sont suggérés sans être choisis.

### Find the towns of a postcode

- **Intention** : quand l'administrateur saisit le code postal d'une adresse, l'application lui
  propose les localités desservies par ce code, par exemple 45240 → LA FERTE ST AUBIN,
  LIGNY LE RIBAULT, MARCILLY EN VILLETTE, MENESTREAU EN VILLETTE, SENNELY. Sert à toutes les
  adresses postales : siège social, salle de jeu, et plus tard lieu d'une session.
- **Décisions** :
  - la source est la base officielle des codes postaux de La Poste (Licence Ouverte 2.0), pas le
    code officiel géographique de l'INSEE, qui ne contient aucun code postal ;
  - la localité d'une adresse est le libellé d'acheminement de La Poste, qui diffère parfois du
    nom de la commune (Colmars → COLMARS LES ALPES) ;
  - la localité est proposée telle que La Poste l'écrit, en majuscules sans accents, forme
    attendue sur la dernière ligne d'une adresse (NF Z10-011) ;
  - un code postal peut desservir plusieurs localités : l'application propose, elle ne déduit pas.
  - à l'écran, une seule localité remplit le champ ; plusieurs sont suggérées sans être
    choisies ; rien n'est cherché avant les 5 chiffres ; si la recherche échoue, rien n'est
    suggéré et la saisie reste libre, sans message.
- **Questions ouvertes** : refuser une localité absente de la base, ou la laisser libre ?

### Find the postcodes of a town

- **Intention** : quand l'administrateur saisit la localité d'une adresse, l'application lui
  propose les codes postaux qui la desservent, par exemple ORLEANS → 45000, 45100. C'est le
  sens inverse de *Find the towns of a postcode*, avec la même source La Poste.
- **Décisions** :
  - une localité peut avoir plusieurs codes postaux, et des localités homonymes existent dans
    plusieurs départements (OLIVET → 45160, 53410) : l'application propose tous leurs codes ;
  - l'adaptateur La Poste met la saisie à la norme de La Poste : majuscules sans accents, tirets
    et apostrophes remplacés par des espaces, les mots SAINT et SAINTE abrégés en ST et STE
    (mais SAINTES, la ville, reste en toutes lettres) ;
  - à l'écran, un code postal unique remplit le champ seulement s'il est vide ; plusieurs codes
    sont suggérés ; si la recherche échoue, rien n'est suggéré, sans message.

## Compétition : la Nationale 4 de la Ligue du Centre-Val de Loire

Depuis le 23 octobre 2026, le thème *Compétitions* est découpé pour un premier besoin : un
bounded context `competition` à part (ADR 0027), des slices nommées d'après leur cas
d'usage, chacune passée au crible YAGNI.

L'ADR 0053 lève la pause posée par l'ADR 0032 : les slices « à venir » de cette section peuvent être
planifiées.

**Le besoin.** Les clubs créés dans l'application engagent chacun une équipe dans le championnat
interclubs de Nationale 4 de la Ligue du Centre-Val de Loire, dont le Loiret est l'un des six
comités : huit équipes, sept rondes, six échiquiers. Un calendrier fixé en début de saison donne
les rencontres de chaque ronde. Avant la ronde, le capitaine compose son équipe et peut imprimer la
feuille de match ; après la ronde, il saisit les résultats.

**Règles retenues**, d'après le A02 et les règles générales R01 de la saison 2026-2027, décrites
avec nos mots (ADR 0018) :

- l'organisateur d'une compétition décide qui peut y jouer. La Fédération organise la Top 16 à la
  Nationale 3, avec des clubs de toute Ligue. Une Ligue organise la Nationale 4 et les divisions
  régionales, pour ses clubs selon la pratique, car aucun texte lu ne l'écrit. Un comité organise
  les divisions départementales. Une Ligue regroupe plusieurs comités : celle du Centre-Val de Loire
  en compte six (Cher, Eure-et-Loir, Indre, Indre-et-Loire, Loir-et-Cher et Loiret) ;
- la Nationale 4 se joue en groupes de 8 ou 10 équipes, en toutes rondes (sept ou neuf rondes),
  sous la responsabilité de la Ligue, qui fixe le nombre de ses groupes, les compose, nomme le
  directeur de groupe et peut apporter des modifications mineures. Les dates des rondes viennent du
  calendrier fédéral ; le directeur de groupe conçoit les appariements et fixe les lieux. L'heure
  de début est 14h15, sauf contrordre ;
- six échiquiers : le A02 laisse aux Ligues le choix d'une Nationale 4 à six échiquiers (3.7.a,
  huit par défaut), et le porteur du projet indique que c'est le cas dans le Loiret, sans règlement
  local publié. La Ligue décidant, nous supposons que c'est le cas de toute la Ligue du
  Centre-Val de Loire (à confirmer). Le nombre d'échiquiers est donc une donnée de la compétition ;
- l'équipe première nommée dans les appariements, celle qui reçoit, a les blancs aux échiquiers
  impairs et les noirs aux échiquiers pairs (3.2) ;
- seuls les licenciés A peuvent jouer, et la licence peut être prise jusqu'à l'heure de début de
  la rencontre (3.6.d, 3.7.a). Une infraction coûte à l'équipe un forfait administratif et deux
  points de parties ;
- écart d'Elo : l'Elo retenu est le dernier publié ; quand deux membres de l'équipe ont des Elo qui
  diffèrent de plus de 100 points, le mieux classé joue devant l'autre (3.6.e). Le seuil est
  strict (100 passe, 101 est refusé), la règle vaut pour toutes les paires, pas seulement pour les
  échiquiers voisins, et le manquement coûte un forfait administratif au mieux classé. Les textes
  de 2025-2026 et 2026-2027 disent 100, celui de 2009 disait 103 : la valeur de la Ligue du
  Centre-Val de Loire reste à confirmer ;
- un joueur jamais classé reçoit un Elo estimé selon sa catégorie d'âge (R01 5), par exemple 1399
  pour un senior, 1199 pour un U20 à U16 et 999 pour un U14 ou U12 en cadence standard.
  L'application ne stocke pas la date de naissance, donc pas la catégorie d'âge ;
- la composition est une liste ordonnée, sans trou entre les échiquiers, remise au moins 15
  minutes avant le début ; elle ne se modifie plus ensuite (3.6.a). À défaut du capitaine, un
  membre de l'équipe peut la remettre, et chaque équipe a un capitaine titulaire d'une licence
  fédérale (R01 8) ;
- un club peut engager plusieurs équipes, même dans un même groupe. Elles sont numérotées par force
  décroissante, et un joueur ne joue que dans une des équipes d'un groupe, sauf en barrage (1.2,
  3.7.b, 3.7.d) ;
- une équipe compte au plus trois joueurs mutés par match, deux quand elle est de six (3.7.g) ;
- un club engagé aligne une équipe à chaque ronde, faute de quoi c'est un forfait (4.3), que nous
  ne modélisons pas encore ;
- partie gagnée 1 point, perdue 0, nulle non comptée. Le match va à l'équipe qui a le plus de
  points de parties, et il est nul à égalité. Match gagné 3 points, nul 2, perdu 1, perdu par
  forfait sportif 0 ; une exemption ne marque rien (4.1, 4.2). Le classement se fait au total des
  points de match, puis au résultat entre les équipes à départager (points de match, différentiel,
  points « pour »), puis aux différentiels de toute la compétition (4.4).

Sources : [le A02 de la saison
2026-2027](http://echecs.asso.fr/Actus/2864/A02_2026_27_Championnat_de_France_des_Clubs.pdf)
(daté du 14/10/2026) et [les règles générales R01 de la saison
2026-2027](http://echecs.asso.fr/Actus/2864/R01_2026_27_Regles_generales.pdf) (modifiées le
13/06/2026). Le A02 de 2025-2026 dit la même chose sur ces points, hormis deux précisions de
2026-2027 : la remise de la composition par un autre membre que le capitaine, et l'exception des
barrages pour un joueur dans deux équipes d'un même groupe (3.7.d). Aucun règlement de la Ligue du
Centre-Val de Loire n'a été trouvé.

**Contrôle YAGNI.** Le site de la FFE permet déjà de préparer une feuille de match et de la
poster au directeur de groupe. Le A02 exige un document officiel pour la composition (3.6.a), et
le club responsable de la rencontre saisit le procès-verbal sur le site fédéral avant 22 h
(3.11.a). Ce que le site ne fait pas, c'est contrôler la composition avec les membres, les
licences et les Elo que l'application connaît déjà : c'est la valeur de *Compose a team for a
match*. *Print the match sheet* attend que le besoin se confirme : la feuille ne remplace pas le
document officiel.

*Record the results of a match* ferait double emploi avec la saisie du site fédéral. Le 23 octobre
2026, le porteur du projet a donné la raison qui manquait : l'application garde la mémoire du club,
ce que le site ne fait pas. Pour chaque échiquier, le résultat et un commentaire du capitaine ou du
joueur, puis le récit de la ronde écrit par le webmaster ou le capitaine. La slice passe donc avant
*Compose a team for a match* et accepte la double saisie.

*Create a competition*, *Engage a team in a competition* et *Schedule a match* sont des gestes
d'une fois par saison, faits par un administrateur. Le porteur du projet a tranché le 23 octobre
2026 : ni écran ni REST pour *Engage a team in a competition* et *Schedule a match* (YAGNI). Les
cas d'usage seuls suffisent, alimentés en développement comme les clubs de démonstration (voir la
leçon YAGNI plus haut) ; un écran viendra quand un administrateur le demandera. Même choix pour
l'écriture d'un commentaire et d'un récit : seul leur affichage a un écran.

| Slice | Package | Statut | Dépend de |
|---|---|---|---|
| Find the league of a committee | `clubmanagement.leagueofcommittee` | à venir | — |
| Create a competition | `competition.createcompetition` | livrée | — |
| Consult the competitions of the season | `competition.competitionsofseason` | livrée | Create a competition |
| Engage a team in a competition | `competition.engageteam` | livrée | Create a competition |
| Schedule a match | `competition.schedulematch` | à venir | Engage a team in a competition |
| Consult the calendar of a competition | `competition.calendarofcompetition` | à venir | Schedule a match |
| Record the results of a match | `competition.recordmatchresults` | à venir | Schedule a match, Register a new member |
| Consult a match | `competition.matchofcompetition` | à venir | Record the results of a match, Consult the calendar of a competition |
| Comment a board of a match | `competition.commentboard` | à venir | Record the results of a match |
| Write the report of a match | `competition.writematchreport` | à venir | Record the results of a match |
| Compose a team for a match | `competition.composeteam` | à venir | Schedule a match, Register a new member |
| Print the match sheet | `competition.printmatchsheet` | à venir | Compose a team for a match |
| Consult the standings of a competition | `competition.standingsofcompetition` | à venir | Record the results of a match |

Ordre proposé : la démonstration de la ronde 1, ci-dessous, passe par sept slices du
tableau, de *Engage a team in a competition* à *Write the report of a match* (le contrôle de la
Ligue d'un club attend *Find the league of a committee* : les huit clubs de démonstration sont du
Loiret). *Compose a team for a match*, *Print the match sheet* et le classement suivent. Les slices
de consultation sont celles par lesquelles l'administrateur voit où il en est : la liste des
compétitions, le calendrier avec ses rondes jouées, la rencontre, le classement.

### La démonstration de la ronde 1

Le 23 octobre 2026, le porteur du projet demande de voir la compétition vivre dans l'application :
il est capitaine d'une équipe d'Orléans (« Les Cavaliers de la Loire », DEMO01, club de
démonstration) engagée en Nationale 4 pour la saison 2026-2027. La première ronde, jouée le 11
octobre 2026 contre Pithiviers (« Pithiviers Roque Club », DEMO05), doit montrer, échiquier par
échiquier, le résultat et un commentaire, puis le récit de la ronde. Le jeu d'essais de
développement (`DevelopmentData`) la crée par les cas d'usage, comme les clubs : il vide les tables
et rejoue la démonstration à chaque démarrage.

Ordre des slices, choisi pour que l'écran s'enrichisse à chaque pas :

1. *Engage a team in a competition* : cas d'usage et persistance, ni REST ni écran ;
2. *Schedule a match* : idem ;
3. *Consult the calendar of a competition* : REST, contrat et écran, la ronde 1 « à jouer » ;
4. *Record the results of a match* : cas d'usage et persistance, la ronde devient « jouée » ;
5. *Consult a match* : REST, contrat et écran, les échiquiers, les joueurs et les résultats ;
6. *Comment a board of a match* : cas d'usage et persistance, les commentaires sur l'écran de la
   rencontre ;
7. *Write the report of a match* : idem, le récit.

Le canevas de la rencontre. Orléans reçoit, donc ses joueurs ont les blancs aux échiquiers impairs.
Seuls les licenciés A jouent, du mieux classé au moins bien classé ; les Elo viennent des données
de développement, dont le tirage est fixe.

| Éch. | Blancs | Noirs | Résultat |
|---|---|---|---|
| 1 | Bastien Durand (Orléans, 2092) | Hugo Moreau (Pithiviers, 2313, MF) | 0-1 |
| 2 | Élodie Morel (Pithiviers, 2049) | Fabien Fournier (Orléans, 2028) | ½-½ |
| 3 | Antoine Robert (Orléans, 2009) | Damien Roux (Pithiviers, 1897) | 1-0 |
| 4 | Antoine Leroy (Pithiviers, 1836) | Inès Leroy (Orléans, 1904) | 0-1 |
| 5 | Alice Bernard (Orléans, 1871) | Inès Lefebvre (Pithiviers, 1829) | ½-½ |
| 6 | Bastien Laurent (Pithiviers, 1773) | Damien Michel (Orléans, 1839) | ½-½ |

Orléans l'emporte de justesse, avec deux victoires contre une. Les deux licenciées B d'Orléans
(Gaëlle Dubois et Chloé Simon) restent sur le banc. Les commentaires et le récit, entièrement
imaginaires, sont rédigés quand leurs slices existent, et montrés au porteur du projet avant d'être
écrits dans le jeu d'essais.

Hypothèses retenues, sauf avis contraire :

- l'auteur d'un commentaire ou d'un récit est un membre de l'un des deux clubs, sans rôle de
  capitaine ni de webmaster (hors backlog ; l'authentification est différée, ADR 0019) ;
- un commentaire par échiquier, ajouté après la saisie du résultat ; un récit par club et par
  rencontre ; ni l'un ni l'autre ne se modifie (YAGNI) ;
- ni écran de saisie, ni REST d'écriture, pour l'engagement, la rencontre, le commentaire et le
  récit : le jeu d'essais appelle les cas d'usage, et seules les consultations ont un écran ;
- la saisie des résultats ne contrôle ni la licence A ni l'écart d'Elo : ces règles sont celles de
  *Compose a team for a match*, pour les rondes à venir. Le jeu d'essais les respecte ;
- pas de « club par défaut » : Orléans est DEMO01. La notion viendra avec un écran « ma rencontre » ;
- seule la rencontre Orléans–Pithiviers est jouée. Les trois autres de la ronde 1 et le classement
  viennent plus tard, le classement les exigeant toutes ;
- le récit s'appelle `MatchReport` dans le code (à valider) ;
- la date du 11 octobre 2026 vient du calendrier fédéral et ne vit que dans le jeu d'essais, jamais
  dans le domaine (décision à consigner dans un ADR : l'ADR 0018 vise les données de référence,
  pas sept dates
  d'événement ; la lecture juridique est au porteur du projet) ;
- chaque slice qui stocke des données a sa migration Flyway, validée par le porteur du projet, et
  les textes libres (commentaires, récits) ajoutent un traitement au registre des traitements.

### Create a competition

- **Intention** : l'administrateur crée la compétition d'une saison, avec son nom, la Ligue qui
  l'organise et le nombre d'échiquiers de ses équipes. Par exemple « Nationale 4 », organisée par
  la Ligue du Centre-Val de Loire, six échiquiers, pour la saison 2026-2027.
- **Décisions proposées** :
  - le formulaire demande le nom, la Ligue organisatrice et le nombre d'échiquiers : la saison est
    la saison courante (ADR 0025), et la division reste dans le nom. La Ligue n'est plus dans le
    nom, parce qu'elle est le lien avec la localisation des clubs (ADR 0027) ;
  - la Ligue organisatrice est une donnée de la compétition, nommée `organizingLeague` ; la
    Fédération et le comité attendront une compétition qui en a besoin (YAGNI) ;
  - la Ligue est d'abord désignée par son nom. Choisir sa Ligue dans une liste (les régions de
    l'INSEE) viendra avec *Find the league of a committee* ;
  - le nombre d'échiquiers est un entier strictement positif, refusé sinon. Livré : l'invariant
    vit dans l'agrégat `Competition`, qui lève `CompetitionNeedsAtLeastOneBoard`, et un second
    scénario le décrit ;
  - le nombre de rondes ne se déclare pas : il découle du calendrier (YAGNI) ;
  - le contexte a sa propre saison plutôt que d'emprunter celle de `clubmanagement` : une slice ne
    possède pas le modèle d'un autre contexte (ADR 0027).
- **Premier test**, en langage métier : quand l'administrateur crée la compétition « Nationale 4 »
  organisée par la Ligue du Centre-Val de Loire et jouée sur six échiquiers, il est informé que la
  compétition « Nationale 4 » a été créée pour la saison 2026-2027, organisée par cette Ligue et
  jouée sur six échiquiers. Un second scénario décrit le refus d'une compétition sans échiquier.
- **État** : livrée. Acceptation, cas d'usage, persistance, REST, contrat Pact et écran
  (`POST /api/competitions`, avec le vidage de la table au démarrage du profil dev, et l'écran
  `/competitions/new`), puis les règles ArchUnit du contexte et l'extension de PIT.
- **Couches** : acceptation, cas d'usage, persistance, REST, contrat et écran. L'écran est voulu
  pour cette première slice, qui pose aussi le squelette du contexte (package, migration, REST,
  contrat, règles ArchUnit) : le geste ne se fait qu'une fois par saison, donc le formulaire reste
  minimal.
- **Questions ouvertes** : deux compétitions de même nom, de même Ligue et de même saison ?
  L'effectif du groupe (8 ou 10 équipes) se déclare-t-il à la création, ou se constate-t-il aux
  engagements ? Une Ligue qui a plusieurs groupes de Nationale 4 : une compétition par groupe, ou
  une compétition par Ligue qui contient des groupes ?

### Consult the competitions of the season

- **Intention** : l'administrateur voit les compétitions de la saison courante, avec leur nom, la
  Ligue qui les organise et leur nombre d'échiquiers, sous le titre de la saison. Par exemple, pour
  2026-2027 : « Nationale 4 », Ligue du Centre-Val de Loire, six échiquiers.
- **Décisions proposées** :
  - la saison est la saison courante (ADR 0025). Elle est affichée en titre, même quand aucune
    compétition n'existe : la réponse porte la saison et la liste ;
  - seules les compétitions de la saison courante sont listées ; celles d'une autre saison existent
    dans la base, sans écran pour l'instant ;
  - la liste est triée par nom, puis par Ligue, sans tenir compte des accents ni des majuscules
    (comme les clubs d'un comité) : « Élite 1 » vient entre « départementale 2 » et « Nationale 4 ».
    Le cas d'usage trie, l'écran garde l'ordre reçu. Ni recherche, ni pagination, ni filtre (YAGNI,
    comme pour les membres d'un club) ;
  - la lecture passe par le port `CompetitionRepository` (une requête par saison) : la liste ne
    joint aucun autre agrégat, ce que vise l'ADR 0024 pour un port de lecture ;
  - la réponse ne porte pas d'identifiant de compétition : aucun écran n'en a besoin, les slices
    qui ouvrent une compétition l'ajouteront ;
  - la liste s'enrichira des équipes engagées et des rondes jouées au fil des slices suivantes.
- **Premiers tests**, en langage métier : quand l'administrateur consulte les compétitions de la
  saison 2026-2027 après la création de « Nationale 4 », organisée par la Ligue du Centre-Val de
  Loire et jouée sur six échiquiers, il voit la saison 2026-2027 et cette compétition. Une
  compétition d'une autre saison n'est pas listée. Sans compétition, il est informé qu'il n'y en a
  aucune pour la saison.
- **État** : livrée. Trois scénarios d'acceptation, cas d'usage (saison affichée, tri par nom puis
  Ligue), requête par saison dans le port et son adaptateur JDBC, REST (`GET /api/competitions`),
  contrat Pact (l'interaction énoncée par le front-end, l'état fournisseur « la compétition
  Nationale 4 de la Ligue du Centre-Val de Loire est créée pour la saison courante ») et écran
  (`/competitions`, lien « Compétitions »).
- **Couches** : acceptation, cas d'usage, persistance (requête par saison), REST
  (`GET /api/competitions`), contrat Pact et écran (`/competitions`, lien « Compétitions »).
- **Questions ouvertes** : l'écran de création mène-t-il à la liste une fois la compétition créée ?
  Faut-il voir les compétitions d'une saison passée ?

### Engage a team in a competition

- **Intention** : l'administrateur engage une équipe d'un club dans une compétition de la saison.
  Par exemple, le club « Les Cavaliers de la Loire » dans la Nationale 4 de 2026-2027 : son équipe 1.
- **Décisions proposées** :
  - `Competition` porte ses équipes engagées (ADR 0027) : l'engagement passe par l'agrégat. Une
    équipe est identifiée par son club et son numéro (3.7.b), et un club peut en engager plusieurs,
    même dans un groupe ;
  - le numéro est attribué, pas saisi : la première équipe d'un club dans la compétition reçoit 1,
    la suivante 2, dans l'ordre des engagements. Le A02 les range par force décroissante : changer
    l'ordre viendra avec un exemple qui le demande (YAGNI) ;
  - le numéro est propre à la compétition : le même club a l'équipe 1 de la Nationale 4 et l'équipe
    1 d'une autre compétition ;
  - le club est désigné par un identifiant propre au contexte (`ClubId` de `competition`), traduit
    à la frontière. L'existence du club n'est pas vérifiée aujourd'hui : personne n'engage à la
    main, et le jeu d'essais engage des clubs qu'il vient de créer. Le port et l'adaptateur
    anticorruption viendront avec le premier exemple qui l'exige : un club inconnu refusé, ou la
    lecture des joueurs du club par *Record the results of a match* (ADR 0027) ;
  - pas de contrôle de la Ligue du club avant *Find the league of a committee* ;
  - pas de limite à 8 ou 10 équipes : l'effectif se constate, il ne se déclare pas (YAGNI) ;
  - ni REST ni écran (23 octobre 2026) : le jeu d'essais appelle le cas d'usage, et engage les huit
    clubs de démonstration dans la Nationale 4.
- **Premiers tests**, en langage métier : quand l'administrateur engage une équipe du club « Les
  Cavaliers de la Loire » dans la compétition « Nationale 4 », le club a l'équipe 1 engagée dans
  cette compétition. Un second scénario : quand il engage une seconde équipe du même club, le club
  a les équipes 1 et 2.
- **État** : livrée, sans REST ni écran (23 octobre 2026). Le scénario d'acceptation (dans la porte
  de build), le domaine (`Competition.engageTeamOf`, numérotation par club, `reconstitute` pour relire
  une compétition avec ses équipes), le cas d'usage `EngageTeam` et la persistance : migration `V16`
  (table `competition_team`, clé primaire sur la compétition, le club et le numéro, aucune clé
  étrangère vers les tables de club). Le `save` de l'adaptateur JDBC insère la compétition si elle
  n'existe pas, remplace ses équipes par celles de l'agrégat, le tout dans une transaction de
  l'adaptateur (ADR 0006) ; `inSeason` relit les équipes de la saison en une seule requête. Le jeu
  d'essais crée la Nationale 4 et y engage l'équipe 1 des huit clubs de démonstration.
- **Couches** : acceptation, cas d'usage, domaine (`Competition` et ses équipes), persistance (une
  table des équipes engagées, avec sa migration Flyway à valider) et jeu d'essais de développement.
  Ni REST, ni contrat, ni écran.
- **Questions ouvertes** : engager deux fois la même équipe est-il une erreur ? Une équipe se
  retire-t-elle (forfait général) ? Le numéro est-il propre à la compétition, ou au club pour toute
  la saison ? Les Ligues sont-elles exactement les régions de l'INSEE, pour le contrôle à venir ?
  Une compétition inconnue donne aujourd'hui un `NoSuchElementException` brut : un refus métier
  viendra avec le premier appelant qui en a besoin. L'ordre dans lequel les équipes ont été engagées
  ne se conserve pas à la relecture (la table ne porte pas de rang) : la règle métier est le numéro
  par club.

### Les slices suivantes

Détaillées quand on les démarrera ; ce qui suit garde les questions déjà constatées.

- *Schedule a match* : l'administrateur fixe une rencontre (ronde, date, équipe qui reçoit, équipe
  visiteuse). Deux équipes engagées et distinctes ; une équipe ne joue qu'une rencontre par ronde.
  Les dates viennent du calendrier fédéral et les appariements du directeur de groupe. Ni REST ni
  écran ; pour la démonstration, une seule rencontre : la ronde 1, le 11 octobre 2026, Orléans reçoit
  Pithiviers. Questions : saisir à la main les 28 rencontres (huit équipes, sept rondes, quatre
  rencontres par ronde), ou générer le calendrier, ce qui n'est pas demandé ? L'heure de début,
  14h15 par défaut, compte-t-elle pour le délai de remise des compositions ?
- *Compose a team for a match*, le cœur : le capitaine place des joueurs de son club aux
  échiquiers de son équipe. Trois cycles : le cas nominal (membres du club, un seul échiquier par
  joueur, sans trou, couleurs dérivées), puis la licence A seule (les données de développement ont
  deux licenciés B par club), puis l'écart d'Elo (100 accepté, 101 refusé, paire non voisine).
  À trancher : une composition contraire aux règles est-elle refusée (recommandé) ou seulement
  signalée ? Une équipe incomplète est-elle permise (le A02 n'interdit que les trous, 3.6.a) ? La
  composition fige-t-elle l'Elo et la licence au moment où elle est faite ? Jusqu'à quand se
  modifie-t-elle ? Un joueur non classé reçoit un Elo estimé selon sa catégorie d'âge (R01 5) :
  faut-il stocker la date de naissance, ou saisir l'Elo estimé ? Les autres règles du A02 sur la
  composition sont à examiner chacune avec un exemple avant d'être codées (YAGNI) : les mutés
  (3.7.g, la mutation n'a pas encore d'opération propre dans Club Management), la nationalité
  (3.7.h), l'Elo supérieur à 2400 (3.7.j), un joueur dans une seule équipe d'un groupe (3.7.d) et
  le nombre de parties déjà jouées (3.7.e).
- *Print the match sheet* : la feuille d'une rencontre, prête à imprimer, avec les échiquiers dans
  l'ordre, les couleurs, le nom, l'identifiant FFE et l'Elo des joueurs des deux équipes, et la
  place des résultats et des signatures. Lecture seule, impression par le navigateur. Question :
  elle ne remplace pas le document officiel exigé par le A02 (3.6.a) ; à quoi sert-elle alors ?
- *Record the results of a match* : pour chaque échiquier, les deux joueurs, identifiés par leur
  identifiant FFE, leur couleur, qui découle de l'échiquier, et le résultat ; le score de la
  rencontre en découle selon le barème retenu plus haut. Aucune composition préalable, et aucun
  contrôle de la licence A ni de l'écart d'Elo : ces règles sont celles de *Compose a team for a
  match*, pour les rondes à venir. Le procès-verbal officiel est saisi sur le site fédéral par le
  club responsable de la rencontre, le club recevant sauf décision contraire (2.5, 3.11.a) : la
  slice garde la mémoire du club et accepte la double saisie. Ni REST ni écran de saisie. Les
  joueurs viennent des membres du club : c'est le premier usage du port et de l'adaptateur
  anticorruption de l'ADR 0027, qui change la règle d'architecture « `competition` ne dépend pas de
  `clubmanagement` » en « seul cet adaptateur en dépend ». Questions : le nom et l'Elo sont-ils
  figés au moment de la saisie ? Une saisie se corrige-t-elle ?
- *Consult the calendar of a competition* : les rondes de la saison avec leur date et leurs
  rencontres, la ronde jouée distinguée de celle qui reste à jouer. Pas d'horloge : une ronde est
  jouée quand les résultats de ses rencontres sont saisis. REST, contrat et écran. Question : une
  ronde dont une partie seulement est saisie est-elle jouée ?
- *Consult a match* : l'écran d'une rencontre, atteint depuis le calendrier : les deux équipes, la
  ronde et la date, puis, pour chaque échiquier, les joueurs (nom, Elo, couleur) et le résultat.
  REST, contrat et écran. Il s'enrichit des commentaires et des récits.
- *Comment a board of a match* : un membre de l'un des deux clubs laisse un commentaire sur un
  échiquier dont le résultat est saisi. Un commentaire par échiquier, sans modification (YAGNI),
  affiché sur l'écran de la rencontre ; ni écran ni REST d'écriture. L'auteur est un membre du club,
  sans rôle. Questions : un joueur peut-il commenter la partie de l'adversaire ? Un commentaire se
  supprime-t-il ? Le texte libre ajoute un traitement au registre des traitements.
- *Write the report of a match* : le récit de la rencontre (`MatchReport`), écrit par un membre
  d'un des deux clubs, qui le raconte à sa façon : un récit par club et par rencontre, sans
  modification, affiché sous les échiquiers ; ni écran ni REST d'écriture, pas d'éditeur de texte
  riche (YAGNI). Questions : les deux clubs écrivent-ils chacun le leur ? Le récit d'un club est-il
  visible de l'autre ? Même traitement au registre que les commentaires.
- *Consult the standings of a competition* : le classement, au total des points de match (3, 2, 1),
  puis au résultat entre les équipes à égalité, au différentiel et aux points « pour » (A02 4.4),
  une nulle ne comptant pas dans le score d'une partie. Il n'est calculé que sur les rencontres
  dont les résultats sont saisis.

Hors backlog, tant qu'aucun cas d'usage ne le demande (YAGNI) : la génération du calendrier, les
forfaits et pénalités, le capitaine comme concept, les coups des parties, les autres divisions et
les écrans de saisie de l'engagement, de la rencontre, du commentaire et du récit.

## ChessMoves : lire et écrire des parties

Demandé le 23 octobre 2026, devenu la priorité le 26 décembre 2026 (ADR 0032). Bounded context
`chessmoves` (ADR 0029), indépendant de Club Management et de Competition.

| Slice | Package | Statut | Dépend de |
|---|---|---|---|
| Replay a game from its PGN | `chessmoves.replaygame` | livrée | — |
| Enter a game move by move | `chessmoves.entergame` | livrée | Replay a game from its PGN |
| Keep a game | `chessmoves.keepgame` | livrée | Enter a game move by move |
| Replay a kept game | `chessmoves.keptgames` | livrée | Keep a game |
| Delete a kept game | `chessmoves.deletegame` | livrée | Replay a kept game |
| Add a variation to a game | `chessmoves.addvariation` | livrée | Replay a kept game |
| Judge a move | `chessmoves.judgemove` | livrée | Replay a kept game |
| Comment a move | `chessmoves.commentmove` | livrée | Judge a move |
| Save a game provisionally and take it up again | `chessmoves.keepgame` | livrée | Keep a game |
| Keep a game from its PGN | `chessmoves.keeppgn` | à venir, après les parties privées | Keep a game |
| Find the kept games reaching a position | `chessmoves.gamesofposition` | à venir | Keep a game from its PGN |

Plus tard, sans rien construire aujourd'hui : dicter une partie, puis photographier sa feuille.

**Lire avec tolérance, écrire strictement.** Un PGN collé sans résultat est accepté à la lecture.
Une partie conservée (*Keep a game*) s'écrit au format PGN complet : la suite des coups se
termine toujours par son résultat (`1-0`, `0-1`, `1/2-1/2`), ou `*` s'il est inconnu.
Les parties sont conservées en base, sans lien avec un club ni un utilisateur (ADR 0034).

**Limites actuelles.** Une partie conservée n'est liée ni à un utilisateur, ni à un club, ni à une
rencontre, et l'API n'est pas sécurisée : toute personne qui la joint lit, conserve et supprime les
parties. C'est acceptable pour un MVP local ou une démonstration privée avec des noms fictifs, pas
pour une ouverture publique (ADR 0019 et 0038). Ces rattachements viendront progressivement, chacun
avec son cas d'usage.

### Enter a game move by move

- **Intention** : le joueur joue les coups des deux camps sur un échiquier et voit la partie
  s'écrire. Rien n'est conservé.
- **Décisions** : le back-end écrit et contrôle chaque coup à partir des coups déjà saisis et des
  cases de départ et d'arrivée ; il demande la pièce quand un pion se promeut. Choisir la seule case
  d'arrivée suffit quand une seule pièce peut y aller (`POST /api/games/moves/to`) ; quand plusieurs
  le peuvent, le joueur choisit la pièce, sauf sur la case où le roi roque : choisir cette case
  (g1, c1, g8 ou c8) joue le roque. Le joueur revient en arrière avec les flèches, et un autre coup
  remplace la suite, même dans une partie terminée, qui est alors rouverte. Depuis le 1er janvier
  2027, à la demande du porteur du projet après ses essais, « Annuler le dernier coup » efface le
  dernier coup joué et rouvre la partie ; il n'agit que lorsque ce coup est à l'écran, et plus sur
  une partie conservée. « Nouvelle partie » ne concerne que l'écran.
- **État** : livrée. REST (`POST /api/games/moves`), contrat et écran « Saisir une partie ».

### Go back and forward while entering a game

- **Intention** : pendant la saisie, le joueur revient sur les coups déjà joués et repart en avant.
- **Règle** : jouer un autre coup depuis une position antérieure remplace la suite, après accord du
  joueur, à qui l'on rappelle que les variantes se feront une fois la partie terminée ; rejouer le coup
  suivant la conserve. Il n'y a pas de variantes à la saisie. La partie conservée est toujours
  entière.
- **Effacer la suite** (1er janvier 2027) : quand un coup antérieur est à l'écran, « Annuler le
  dernier coup » devient « Effacer les coups suivants ». Après accord du joueur, les coups qui suivent
  sont effacés et celui de l'écran reste. Depuis la position de départ, tous les coups sont effacés,
  mais les noms restent. Une partie terminée est rouverte ; une partie conservée ne change pas.
- **Liste des coups** (29 décembre 2026), commune à la saisie et à la relecture : un clic sur un
  demi-coup affiche sa position. La liste a la hauteur de l'échiquier et garde le coup en cours en
  son milieu, en douceur, sans barre de défilement. Elle ne bouge pas pour le coup qu'on vient de
  cliquer, pour qu'un double-clic le retrouve à la même place.
- **État** : livrée. Écran seul : aucun échange avec le back-end ne change.

### Save a game provisionally and take it up again

- **Intention** : le joueur sauvegarde une partie pas encore terminée et la finit plus tard.
- **Décisions** (29 décembre 2026) : le résultat écrit est `*` ; les noms peuvent être donnés dès la
  saisie. Les sauvegardes suivantes et la conservation finale écrivent la **même** partie. Dans
  « Mes parties », « Reprendre » rouvre une partie au résultat `*`. Une variante reste tant que le
  coup qu'elle remplace, et ceux d'avant, n'ont pas changé ; sinon elle disparaît.
- **Décisions** (30 décembre 2026) : une partie qui a un résultat ne se réécrit plus. « Reprendre »
  relit la partie telle qu'elle est conservée, même après un rechargement de la page. « Sauvegarde
  provisoire » et « Fin de partie » attendent le coup en cours d'enregistrement.
- **Limite connue** : deux onglets ou deux requêtes simultanées sur la même partie en cours ; la
  dernière écriture gagne.
- **État** : livrée. REST (`PUT /api/games/{id}`), contrat et écrans.

### Keep a game

- **Intention** : le joueur conserve la partie saisie, avec le nom des deux joueurs et le résultat.
- **Décisions** : le back-end rejoue les coups avant de conserver la partie, et écrit le PGN
  complet. Seuls les noms et le résultat sont demandés, et le résultat (1-0, 0-1 ou ½-½) doit être
  choisi ; les autres étiquettes valent `?`
  (`????.??.??` pour la date). Un nom laissé vide vaut `?`. L'écran propose de conserver une fois
  la partie terminée. La saisie passe par trois états :
  - **en cours** : jouer, « Sauvegarde provisoire », « Fin de partie » (abandon, nulle convenue) ;
  - **terminée**, par le mat ou par « Fin de partie » : l'échiquier est bloqué, les noms et le
    résultat sont demandés ; revenir en arrière et jouer un coup rouvre la partie ;
  - **conservée** : figée.

  « Nouvelle partie » est disponible à tout moment.
- **Mat** : il termine la partie, l'écran annonce le camp vainqueur et fixe le résultat. Le back-end
  écrit le résultat du mat quel que soit celui annoncé.
- **État** : livrée. REST (`POST /api/games`), table `game` (migration `V17`, la `V16` étant prise
  par *Engage a team*), contrat et écran « Saisir une partie ».
- **Copie sur l'ordinateur** : une fois la partie conservée, « Télécharger le PGN » en fait un
  nouveau fichier, nommé `nom_des_blancs_B_nom_des_noirs_N.pgn` (les espaces deviennent `_`, un nom
  vide devient `Inconnu`). Le joueur utilise Safari, qui ne permet pas à une page de choisir un répertoire ni
  de compléter un fichier existant : ces deux options sont écartées (26 décembre 2026).

### Replay a kept game

- **Intention** : le joueur voit la liste des parties conservées et en consulte une.
- **Décisions** : la liste donne les joueurs et le résultat, triée par nom des blancs puis des noirs,
  dans l'ordre alphabétique français : sans tenir compte des accents ni des majuscules (aucune date
  n'est conservée). « Consulter » rejoue la partie dans l'écran « Rejouer une partie », à partir de
  son PGN, sans le mettre dans l'adresse. Cet écran a alors son propre chemin, `/games/consult` : le
  menu « Rejouer une partie » ouvre ainsi un écran vide. En consultation, la partie s'affiche avant
  son PGN, pour que l'échiquier et les flèches tiennent dans la fenêtre.
- **État** : livrée. REST (`GET /api/games`), contrat et écran « Mes parties ».

### Delete a kept game

- **Intention** : le joueur supprime une partie dont il ne veut plus.
- **Décisions** : un bandeau demande confirmation avant la suppression en base, qui est définitive.
  Il prend le focus : une longue liste le laisserait sinon hors de l'écran.
  Safari ne permet pas à une page d'effacer un fichier : le bandeau donne le nom du PGN à supprimer
  à la main dans les Téléchargements.
- **État** : livrée. REST (`DELETE /api/games/{id}`), contrat et écran « Mes parties ».

### Judge a move

- **Intention** : sur une partie terminée et conservée, le joueur dit ce que vaut un coup joué.
- **Exemple** : sur « 1. e4 e5 2. Cf3 », juger 2. Cf3 bon coup donne « 1. e4 e5 2. Cf3! ».
- **Décisions** (1er janvier 2027) : six jugements, de « Très bon coup (!!) » à « Très mauvais coup
  (??) » ; un seul par coup, qu'on peut changer ou retirer. Écrits dans le PGN (ADR 0045). À l'écran,
  sous le coup affiché, une liste « Jugement du coup », utilisable au clavier ; la liste des coups
  montre le signe, et son nom est lu. Les coups d'une variante ne se jugent pas encore.
- **Limite connue** : deux écritures simultanées sur la même partie ; la dernière gagne.
- **État** : livrée. REST (`GET /api/games/{id}/judgements`, `PUT` et `DELETE
  /api/games/{id}/moves/{move}/judgement`), contrat et écran de consultation.

### Comment a move

- **Intention** : sur une partie terminée et conservée, le joueur écrit ce qu'il pense d'un coup joué.
- **Exemple** : sur « 1. e4 e5 2. Cf3 », commenter 2. Cf3 donne « 1. e4 e5 2. Cf3 {Attaque e5.} ».
- **Décisions** (1er janvier 2027) : un commentaire par coup, qu'on remplace, ou qu'on retire en vidant
  le champ. Texte libre sur une ligne, sans « } » (ADR 0045). À l'écran, sous le jugement, un champ
  « Commentaire », enregistré quand on le quitte. Les coups d'une variante ne se commentent pas encore.
- **Limites connues** : deux écritures simultanées, la dernière gagne ; la liste des coups ne montre
  pas quels coups sont commentés ; aucune longueur maximale.
- **État** : livrée. REST (`GET /api/games/{id}/comments`, `PUT` et `DELETE
  /api/games/{id}/moves/{move}/comment`), contrat et écran de consultation.

### Add a variation to a game

- **Intention** : sur une partie conservée, le joueur propose d'autres coups à la place d'un coup
  joué. Les coups joués ne changent pas.
- **Exemple** : sur « 1. e4 e5 2. Cf3 », proposer Fc4 à la place de 2. Cf3 donne
  « 1. e4 e5 2. Cf3 (2. Fc4) ».
- **Décisions** (29 décembre 2026) :
  - depuis « Consulter », un double-clic sur le coup **remplacé** ; l'échiquier revient juste avant
    lui ;
  - chaque coup proposé est enregistré aussitôt, dans le PGN de la partie ; « Annuler le dernier
    coup » corrige, et une variante sans coup disparaît ;
  - une variante commence par un autre coup que le coup joué ;
  - aucune proposition tant que les variantes déjà conservées ne sont pas lues ;
  - un seul niveau et une seule variante par coup : un nouveau double-clic, sur le coup remplacé ou
    sur un coup de la variante, reprend la variante à sa fin ;
  - pas encore de nom de commentateur : il viendra avec *Annotate a move*.
- **Constaté en construisant** : `chesslib` donne les variantes à plat et mal placées ; notre
  adaptateur lit lui-même les parenthèses
  ([ADR 0037](adr/0037-variantes-ecrites-dans-le-pgn.md)).
- **Questions ouvertes** : plusieurs variantes pour un même coup ; variantes dans une variante (3 ou
  4 niveaux suffiraient) ; les variantes d'un PGN collé, que « Rejouer » ne montre pas.
- **État** : livrée. REST (`GET /api/games/{id}/variations`,
  `PUT /api/games/{id}/variations/{insteadOf}`), contrat et écran de consultation. La saisie au
  plateau est commune à cet écran et à « Saisir une partie ».

### Replay a game from its PGN

- **Intention** : le joueur colle le PGN d'une partie et la parcourt coup par coup, de sa position
  de départ jusqu'à son dernier coup. Par exemple « 1. Nf3 Nf6 » donne trois positions : celle de
  départ, puis une après chaque coup.
- **Score final** : sous la liste des coups, l'écran écrit « 1-0 · Victoire des blancs »,
  « 0-1 · Victoire des noirs » ou « ½-½ · Partie nulle » ; rien quand le résultat est inconnu. Le
  résultat écrit après le dernier coup l'emporte sur l'étiquette `Result`.
- **Noms des joueurs** : chacun est écrit de son côté de l'échiquier, au-dessus et au-dessous, et suit
  l'échiquier retourné ; un nom inconnu (`?`) n'écrit rien. À la saisie et à la reprise, il apparaît
  dès qu'il est donné ; à la relecture, il est lu dans les étiquettes du PGN. Écran seul.
- **Enregistrer et copier** : la partie rejouée se télécharge (`blanc_B_noir_N.pgn`) ou se copie
  dans le presse-papiers. Une bulle d'aide dit, à côté de chaque téléchargement, que le fichier va
  dans le dossier « Téléchargements ».
- **Partie venue de « Mes parties »** : son PGN, intitulé « PGN », n'est pas modifiable.
- **Décisions proposées** :
  - la position de départ est la position standard ; une FEN donnée par les étiquettes du PGN
    vient avec un test à elle ;
  - le back-end renvoie, pour chaque coup, sa notation et la position (FEN) qui en résulte : le
    front-end ne calcule aucune règle (ADR 0009) ;
  - `chesslib` reste derrière un port du contexte, dont seul un adaptateur dépend (ADR 0029) ;
  - un PGN illisible ou un coup illégal est refusé avec un message métier qui nomme le coup.
- **Premier test**, en langage métier : quand le joueur rejoue une partie sans coup, il voit la
  position de départ. Le suivant rejoue « 1. Nf3 Nf6 » et vérifie la position après chaque coup,
  sur un coup qui n'est pas une poussée de deux cases : la case « en passant » de la FEN attend un
  test de caractérisation de `chesslib`, pour ne pas deviner sa convention.
- **Couches** : acceptation, cas d'usage, adaptateur `chesslib`, REST, contrat et écran. Pas de
  persistance. L'écran est validé sur une maquette basse fidélité avant d'être codé (ADR 0009).
- **État** : livrée. REST (`POST /api/games/replay`, rien n'est conservé), contrat et écran « Rejouer
  une partie » ; les coups sont affichés avec les initiales françaises des pièces. L'échiquier est
  `cm-chessboard` (ADR 0033).
- **Constaté en construisant**, avec `chesslib` 1.3.7 :
  - elle fonctionne sous Java 26 et amène `commons-lang3` en dépendance transitive ;
  - son lecteur de SAN accepte un pion qui avance de trois cases (`e5` depuis la position de
    départ) : l'adaptateur n'accepte un coup que s'il figure parmi les coups légaux de la
    position ;
  - `MoveList.addSanMove` travaille sur un plateau partagé par le fil d'exécution : avec ses deux
    indicateurs à `false` il continue l'appel précédent au lieu de repartir de la position. Un
    test de régression garde ce piège ;
  - son lecteur de PGN refuse lui-même certains coups illégaux de pièce (`Ke2`) sans les nommer,
    et lit un texte qui n'est pas une partie comme une partie sans coup : l'adaptateur exige
    exactement une partie ;
  - la case « en passant » de la FEN s'écrit après chaque poussée de deux cases, même sans capture
    possible (`e3` après 1.e4) : nous gardons ce comportement par défaut de la bibliothèque, qui
    semble suivre la FEN d'origine, ce que nous n'avons pas vérifié dans sa spécification.
- **Questions ouvertes** :
  - un coup de pièce illégal est refusé par le lecteur de `chesslib` avec un message qui ne le
    nomme pas, alors qu'un pion illégal l'est par nos règles (« 2. e5 »). Écrire notre propre
    lecture du texte des coups, pour que les règles disent toujours laquelle est illégale ?

### Keep a game from its PGN

- **Intention** : le joueur conserve une partie écrite ailleurs, sans rien en perdre.
- **Exemple proposé** :

  > **Étant donné** une partie venue d'un autre logiciel, avec un commentaire sur son premier coup
  > **Quand** le joueur la conserve
  > **Alors** il la retrouve dans ses parties, avec son commentaire

- **Périmètre proposé** : une seule partie, collée depuis « Rejouer une partie ». Ni fichier, ni lot.
- **Règles décidées le 31 décembre 2026**, à consigner dans un ADR avec la slice :
  - le PGN importé est la référence : son texte est conservé intégralement et se récupère tel quel ;
  - aucune opération ne le réécrit : ni variante ajoutée, ni reprise ;
  - la légalité de la ligne principale est contrôlée avant de conserver la partie ;
  - une partie importée sans résultat n'est pas une partie en cours de saisie ;
  - ce que Chess Manager ne lit pas ou ne montre pas est dit au joueur ;
  - pas de variante ajoutée à une partie importée dans la première version ; oui à terme.
- **Tests** : chaque anomalie ci-dessous qui concerne la slice devient un test automatisé, en cycle
  RED, GREEN, REFACTOR.
- **Migration** : marquer l'origine d'une partie (saisie ou importée) en demandera une, à approuver.
- **Constaté le 31 décembre 2026** avec l'adaptateur actuel et `chesslib` 1.3.7, à fixer par des
  tests :
  - un commentaire « ; » coupait la ligne principale sans erreur : corrigé (PR #44) ;
  - un commentaire qui contient des parenthèses est pris pour une variante, qui est alors refusée ;
    de même pour un commentaire dans une variante ;
  - une sous-variante est ignorée ; de deux variantes du même coup, la seconde écrase la première ;
  - ajouter une variante réécrit le PGN : les étiquettes connues deviennent « ? », les autres, les
    commentaires et les signes disparaissent ;
  - notre écriture n'écrit ni `SetUp` ni `FEN` : une position de départ personnalisée serait perdue ;
  - « 0-0 » et un texte de plusieurs parties sont refusés ;
  - les signes (`$1`, `!`), les temps de pendule, les fins de ligne Windows et la marque d'ordre des
    octets sont acceptés à la lecture.
- **Pièges** :
  - la liste des parties exige les étiquettes `White`, `Black` et `Result` : une partie sans elles ne
    doit pas la faire échouer ;
  - consulter une partie lit ses variantes : un commentaire ne doit pas l'en empêcher ;
  - une partie importée sans résultat ne doit pas être « reprise », ce qui la réécrirait.
- **Données personnelles** : une partie importée porte de vrais noms, alors que l'ADR 0038 et le
  registre des traitements demandent des noms fictifs. Pas de vrais noms sur un serveur tant que les
  règles de confidentialité ne sont pas établies.
- **Question ouverte** : un navigateur remplace les fins de ligne Windows d'un texte collé. « Tel
  quel » s'entend-il du texte reçu par l'application ?

### Find the kept games reaching a position

- **Intention** : le joueur montre une position et retrouve les parties conservées qui y sont passées.
- **Exemple proposé** :

  > **Étant donné** la partie conservée « 1. Cf3 d5 2. d4 »
  > **Quand** le joueur cherche la position atteinte après 1. d4 d5 2. Cf3
  > **Alors** il retrouve cette partie

- **Piste** : le PGN reste la référence (ADR 0034), sans format maison. La recherche s'appuie sur un
  index des positions dans PostgreSQL, calculé à partir des PGN et reconstructible à tout moment :
  ni broker, ni Event Sourcing, ni autre base. Il demandera une migration et un ADR.
- **Identité d'une position** : pièces, trait, roques, et la prise en passant seulement si elle est
  légale ; pas les compteurs. Elle porterait son propre type (`PositionKey`), sans changer `Position`,
  qui sert à l'affichage. `getFen(false, true)` de `chesslib` ne suffit pas : il garde la case quand
  le pion qui pourrait prendre est cloué.
- **Variantes** : l'index commencerait par la ligne principale ; les positions analysées dans les
  variantes en resteraient distinctes.
- **État** : à venir, après *Keep a game from its PGN*.

### Hypothèse future : des analyses personnelles d'une partie

Notée le 31 décembre 2026. **Non découpée : ni agrégat, ni table, ni bounded context aujourd'hui.**

> Une partie peut recevoir plusieurs analyses personnelles indépendantes, exportables en PGN enrichi
> sans modifier le PGN d'origine.

- **Partie** (`Game`), saisie ou importée : le PGN importé, dit « PGN d'origine », reste immuable.
- **Analyse** (`GameAnalysis`, nom à confirmer), celle d'une personne et non d'un moteur : variantes,
  commentaires, évaluations, annotations pédagogiques.
- **À trancher par un ADR le moment venu** : aujourd'hui les variantes d'une partie saisie sont dans
  son PGN (ADR 0037), et *Annotate a move* prévoyait le même chemin. Deux emplacements
  coexisteraient.
- **Questions à poser une par une** :
  - analyse-t-on aussi les parties saisies, et que deviennent leurs variantes ?
  - qui est l'auteur d'une analyse, sans compte utilisateur ?
  - supprimer une partie supprime-t-il ses analyses ?

## Les parties : demandes à ranger

Demandées les 26 et 27 décembre 2026. On en prend **une seule** à la fois, avec son premier
exemple ; la première choisie était *Annotate a move*, qui passe après *Keep a game from its PGN*
(31 décembre 2026). Elles forment trois chaînes, chacune rangée
selon ce dont elle a besoin.

Une règle les traverse : `chessmoves` garde des parties indépendantes de toute équipe et de toute
compétition.

L'ADR 0053 lève la pause de l'ADR 0032 : les chaînes *Désigner les joueurs* et *Rattacher à une
compétition* peuvent être planifiées.

### Annoter sa partie

Une partie a deux phases (27 décembre 2026) :

1. **Saisir** : la partie est entrée en entier, d'un seul tenant, sans variante. C'est *Enter a game
   move by move*, livrée.
2. **Annoter** : sur la partie terminée, le joueur ajoute des commentaires, des signes sur la qualité
   du coup, des évaluations et des variantes. Les coups joués ne changent pas.

La saisie est terminée quand la partie est conservée. Seule une partie conservée s'annote, et ses
annotations sont conservées avec elle.

Pour le commentateur, **tout se fait en même temps**, sans étape ni validation intermédiaire :
commentaires, jugement d'un coup, évaluation de la position (qui est mieux), variantes et
commentaires sur les variantes. Les slices ci-dessous ne sont que l'ordre dans lequel on construit
ces outils.

L'annotation est faite par un **commentateur**, un seul par partie pour l'instant. Il donne
simplement un nom, ou un prénom, sous lequel les membres du club le reconnaissent. Plus tard, il
devra être connecté pour annoter une partie conservée, et l'on indiquera alors nom, prénom, surnom,
etc. (connexion différée, ADR 0019). Ce nom est une donnée personnelle : la première slice qui le
conserve met à jour le registre des traitements. Question : ce commentaire est-il celui de *Comment
a board of a match* ?

| Slice | Contexte | État | Dépend de |
|---|---|---|---|
| Judge a move | `chessmoves` | livrée | Keep a game |
| Comment a move | `chessmoves` | livrée | Judge a move |
| Annotate a move of a variation | `chessmoves` | à venir | Comment a move, Add a variation to a game |
| Evaluate a position | `chessmoves` | à venir | Judge a move |
| Propose a variation with the keyboard | écran | à venir | Add a variation to a game |
| Add a variation to a game | `chessmoves` | livrée | Keep a game |
| Confront the analysis with an engine | à décider | à venir | Add a variation to a game, Comment a move, Evaluate a position |
| Confront the analysis with an AI | à décider | à venir | Confront the analysis with an engine |

- **Ajouter une variante** : livrée, voir *Add a variation to a game*. Demande d'origine, avec son
  premier exemple proposé :

  > **Étant donné** la partie « 1. e4 e5 2. Cf3 »
  > **Quand** le joueur propose Fc4 après 1... e5
  > **Alors** la partie se lit « 1. e4 e5 2. Cf3 (2. Fc4) »

  L'écran « Rejouer une partie » permet déjà de se placer sur un coup. Geste souhaité : un
  double-clic. Le porteur se contenterait de 3 ou 4 niveaux ; le PGN n'en limite aucun. Question :
  faut-il vraiment une limite, qui serait une règle de plus ?
- **Juger un coup** : livrée, voir *Judge a move*.
- **Commenter un coup** : livrée, voir *Comment a move*.
- **Évaluer, annoter une variante** : à venir. Évaluations proposées : égalité, peu
  claire, avantage léger, net ou décisif, pour les Blancs ou les Noirs.
- **Nom du commentateur** : la première slice livrée ne le demande pas (1er janvier 2027,
  proposition à confirmer). Il viendrait avec la connexion ; tant qu'il manque, la règle du seul
  commentateur n'est pas vérifiée.
- **Proposer une variante au clavier** : aujourd'hui seul le double-clic l'ouvre, ce qui ne
  respecte pas l'ADR 0040.
- **Confronter à un moteur, puis à une IA** : le joueur compare son analyse à la leur. Chacun demande
  un ADR (quel moteur et quelle licence, quelles données sortent de l'application).

### Désigner les joueurs

| Slice | Contexte | État | Dépend de |
|---|---|---|---|
| Find a player by name | `clubmanagement` | à venir | Register a new member |
| Suggest known players for a game | écran | à venir | Find a player by name, Keep a game |
| Create a missing player | `clubmanagement`, écran | à venir | Suggest known players for a game, Create a club, Register a new member |

- **Intention** : le nom écrit sur une partie désigne précisément un joueur.
- **Règles** : une partie se garde même avec un nom que Chess Manager ne connaît pas ; un joueur
  célèbre, comme Kasparov, n'oblige à créer aucun club.
- **Parcours souhaité** pour un joueur inconnu : est-il joueur d'un club FFE ? Son club existe-t-il
  dans Chess Manager ? Sinon on crée le club, puis le joueur. Rien n'est lu sur le site de la FFE
  (ADR 0018).
- **Questions ouvertes** :
  - que fera-t-on d'un nom précis (retrouver les parties d'un joueur, par exemple) ? La réponse dit
    s'il faut conserver un identifiant avec la partie, donc une migration ;
  - que faire d'un joueur non licencié à la FFE ?
  - la partie saisie doit-elle survivre à la création d'un club et d'un joueur ?

### Rattacher à une compétition

| Slice | Contexte | État | Dépend de |
|---|---|---|---|
| Attach a game to a competition round | `competition` | à venir | Keep a game, Schedule a match |

- **Règle** : une partie de compétition, à la différence d'une partie historique ou détachée d'une
  compétition FFE, se rattache à un tournoi ou à une compétition par équipes. Si sa ronde est
  inconnue de Chess Manager, la partie est gardée « à classer », puis rattachée plus tard.
- **Compétition suivie en partie** : Chess Manager peut ne s'intéresser qu'aux résultats des joueurs
  du club actif.
- **Club actif** : le club du membre connecté, dont il voit les informations. Ce n'est ni un club
  « géré par l'application » ni un club extérieur. La connexion reste différée (ADR 0019).
- **Questions ouvertes** :
  - la partie se rattache-t-elle à une ronde, ou à l'échiquier d'une rencontre ?
  - les tournois ne sont pas modélisés : les compétitions connues sont par équipes ;
  - qui sait qu'une partie est « à classer » ? Proposition : la compétition, pas `chessmoves` ;
  - « à classer » est-il conservé, ou déduit de l'absence de rattachement ?

## Thèmes, à découper le moment venu

Les thèmes de la gestion de club (Craft Calendar, joueurs et relations avec les clubs, droits et
autorisations) restent indivis : on ne découpe un thème que lorsqu'un cas d'usage est
demandé.

- **Craft Calendar** : bounded context de calendrier générique, indépendant des échecs et
  réutilisable par d'autres applications. Première utilisation prévue : les horaires d'ouverture
  d'un club.
- **Joueurs et relations avec les clubs** : prospects, licences, partenariats, club quitté,
  dirigeants (président, secrétaire, trésorier), visiteurs.
- **Droits et autorisations** : accès des visiteurs et des joueurs externes ; l'authentification est
  découpée en tête de ce document.
- **Compétitions** : les compétitions par équipes sont découpées plus haut ; les tournois ne le sont pas.
- **ChessMoves** : les coups et le déroulement d'une partie, PGN et FEN. Rejouer, saisir, conserver
  supprimer, importer une partie et chercher une position sont découpés plus haut (ADR 0029), comme
  les demandes d'analyse.
- **Intégrations** : Lichess, chess.com, retransmission en direct, moteur Stockfish.
- **Entraînement** : tactique, stratégie, finales, ouvertures, jeu depuis une position.
- **Notifications** des utilisateurs intéressés.
