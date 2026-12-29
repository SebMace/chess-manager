# 39. Un agent Claude Code par bounded context

Date : 2026-12-29

## Statut

Acceptée

## Contexte

Le code compte trois bounded contexts : `clubmanagement`, `competition` et `chessmoves`. Le Product
Owner veut confier chacun à un agent spécialisé, capable de livrer une slice jusqu'à l'écran, et
pouvoir en faire avancer plusieurs à la fois. Il est le seul relecteur. La règle « une pull request
à la fois » (`AGENTS.md`, §18.1) avertit sans bloquer, et elle est conservée.

## Décision

Nous décrivons dans `.claude/agents/` un agent de développement par bounded context
(`club-management`, `competition`, `chessmoves`). `architecte` (transverse) et `vsa-slicer`
(découpage) restent en lecture seule.

- **Un chantier** est une session, un worktree à côté du dépôt (`../chess-manager-<sujet>`), une
  branche et une pull request. En ligne de commande, la session se lance avec
  `claude --agent <nom>` ; ailleurs, on demande l'agent par son nom.
- **Un second chantier en parallèle** reste une exception annoncée (§18.1) : un autre contexte,
  des fichiers distincts et un ordre de fusion connu.
- **Un composant partagé** est modifié par un seul chantier à la fois, dans une petite pull request
  fusionnée en premier. Le simple branchement d'une slice (route, bean, données de développement,
  état du contrat) reste dans la slice.
- **Une migration Flyway et un numéro d'ADR** se prennent après lecture de `main` et des chantiers
  en cours, et se renumérotent si un autre est fusionné avant.
- **Le contrat Pact** se régénère après mise à jour depuis `main`, sans fusion manuelle.
- **Un nouveau contexte** (Game Manager, Chess Training) reçoit d'abord son ADR, puis son package
  et son agent. Rien n'est créé avant un cas d'usage.

## Conséquences

- Les fiches répètent peu de règles : elles renvoient à `AGENTS.md` et aux ADR.
- Rien ne contrôle qu'un agent reste dans son périmètre : ArchUnit protège les dépendances, la
  relecture de la pull request protège le reste.
- Le choix d'un agent au démarrage d'une session de l'application de bureau n'est pas vérifié.
- `docs/slices.md` reste un seul fichier, donc une source de conflits entre chantiers ; le découper
  se décidera au premier conflit réel.
- Craft Calendar reste dans la situation de l'ADR 0016 : aucune extraction sans validation du
  Product Owner.

## Options écartées

- **Agent teams de Claude Code** : expérimentales, et deux coéquipiers qui modifient le même
  fichier s'écrasent.
- **Sous-agents en parallèle depuis une session** : le Product Owner suit moins bien les étapes
  RED et GREEN.
- **Un agent par couche** (back, front) : casse la vertical slice
  ([0004](0004-vertical-slices.md)).
- **Migrations numérotées par date** : demanderait d'autoriser Flyway à appliquer les migrations
  dans le désordre ; sans besoin constaté.
