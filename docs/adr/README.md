# Décisions d'architecture (ADR)

Ce dossier consigne les décisions d'architecture de Chess Manager, au format de Michael Nygard
(voir [0001](0001-enregistrer-les-decisions-d-architecture.md)). Un ADR dit *pourquoi* une
décision a été prise et ce qui a été écarté ; le README et `docs/slices.md` disent *comment* le
code l'applique.

Les ADR 0002 à 0020 ont été consignés rétroactivement le 2026-10-05, à partir du README, de
`docs/slices.md`, de `AGENTS.md` et de l'historique Git. Leur date est celle de la décision quand
elle est connue.

Pour une nouvelle décision : copier [`template.md`](template.md) sous le numéro suivant. Un ADR
accepté n'est plus réécrit : une décision qui change fait l'objet d'un nouvel ADR, et l'ancien
passe au statut « Remplacée par NNNN ».

Le numéro 0026 manque : il est porté par un travail non fusionné. Les numéros 0030 et
0031, proposés par la PR #31, ne sont pas repris (voir
[0038](0038-un-mvp-des-parties-montrable-et-deployable.md)).

| # | Décision | Statut |
|---|---|---|
| [0001](0001-enregistrer-les-decisions-d-architecture.md) | Enregistrer les décisions d'architecture | Acceptée |
| [0002](0002-monolithe-modulaire.md) | Un monolithe modulaire | Acceptée |
| [0003](0003-architecture-hexagonale.md) | Architecture hexagonale vérifiée par ArchUnit | Acceptée |
| [0004](0004-vertical-slices.md) | Organiser le code en vertical slices | Acceptée |
| [0005](0005-java-26-et-spring-boot-4.md) | Java 26 et Spring Boot 4.1.1 | Acceptée |
| [0006](0006-postgresql-et-jdbc-sans-jpa.md) | PostgreSQL et JDBC, sans JPA | Acceptée |
| [0007](0007-flyway-pour-le-schema.md) | Flyway pour le schéma de la base | Acceptée, précisée par 0041 |
| [0008](0008-testcontainers-pour-la-persistance.md) | Testcontainers pour les tests de persistance | Acceptée |
| [0009](0009-front-end-angular-separe.md) | Un front-end Angular séparé, sans règle métier | Acceptée |
| [0010](0010-contrat-pact-front-back.md) | Un contrat consumer-driven avec Pact | Acceptée |
| [0011](0011-acceptation-cucumber-en-langage-metier.md) | Acceptation Cucumber en langage métier | Acceptée |
| [0012](0012-couverture-et-mutation-sans-seuil.md) | Couverture et mutation, sans seuil | Acceptée, périmètre étendu par 0027 et 0035 |
| [0013](0013-ci-github-actions.md) | Intégration continue avec GitHub Actions | Acceptée, précisée par 0035 |
| [0014](0014-trois-agregats-de-la-gestion-de-club.md) | Trois agrégats pour la gestion de club | Acceptée |
| [0015](0015-identifiant-ffe-de-la-personne.md) | L'identifiant FFE appartient à la personne | Acceptée |
| [0016](0016-craft-calendar-contexte-generique.md) | Craft Calendar, un contexte générique | Acceptée |
| [0017](0017-codes-postaux-de-la-poste.md) | Les codes postaux viennent de La Poste | Acceptée |
| [0018](0018-pas-de-reutilisation-des-donnees-ffe.md) | Aucune donnée FFE réutilisée sans autorisation | Acceptée |
| [0019](0019-authentification-differee.md) | Authentification différée | Remplacée par 0047 |
| [0020](0020-priorite-a-chess-decision.md) | Priorité à Chess Decision | Acceptée, pause levée par 0021, priorité remplacée par 0028 |
| [0021](0021-reprise-de-la-gestion-de-club.md) | Reprise de la gestion de club | Acceptée |
| [0022](0022-transaction-d-un-cas-d-usage-dans-infrastructure.md) | La transaction d'un cas d'usage est posée par infrastructure | Acceptée |
| [0023](0023-relire-un-agregat-par-ses-operations.md) | Relire un agrégat en rejouant ses opérations | Acceptée |
| [0024](0024-port-de-lecture-pour-une-liste.md) | Un port de lecture pour une liste qui joint plusieurs agrégats | Acceptée |
| [0025](0025-saison-courante-en-configuration.md) | La saison courante est une constante de configuration | Acceptée |
| [0027](0027-competition-contexte-distinct.md) | Compétition, un bounded context distinct de la gestion de club | Acceptée |
| [0028](0028-retour-a-la-vie-du-club.md) | Retour à la vie du club et aux compétitions | Acceptée, priorité remplacée par 0032 |
| [0029](0029-chessmoves-contexte-distinct.md) | ChessMoves, un bounded context pour les coups et le déroulement d'une partie | Acceptée |
| [0032](0032-les-parties-sur-echiquier-deviennent-la-priorite.md) | Les parties sur échiquier deviennent la priorité | Acceptée, précisée par 0053 |
| [0033](0033-cm-chessboard-pour-l-echiquier.md) | cm-chessboard pour l'échiquier à l'écran | Acceptée |
| [0034](0034-conserver-les-parties-en-base.md) | Les parties conservées sont en base, au format PGN | Acceptée, précisée par 0047 |
| [0035](0035-analyser-le-code-avec-sonarqube-cloud.md) | Analyser le code avec SonarQube Cloud | Acceptée |
| [0036](0036-angular-material-pour-les-composants-graphiques.md) | Angular Material pour les composants graphiques | Acceptée |
| [0037](0037-variantes-ecrites-dans-le-pgn.md) | Les variantes d'une partie sont écrites dans son PGN | Acceptée |
| [0038](0038-un-mvp-des-parties-montrable-et-deployable.md) | Un MVP des parties, montrable et déployable | Acceptée, précisée par 0042 |
| [0039](0039-un-agent-par-bounded-context.md) | Un agent Claude Code par bounded context | Acceptée, précisée par 0052 |
| [0040](0040-une-application-accessible.md) | Une application accessible, au niveau WCAG 2.2 AA | Acceptée |
| [0041](0041-heberger-chess-manager-sur-un-serveur-prive.md) | Héberger Chess Manager sur un serveur, avec un accès par mot de passe | Acceptée, précisée par 0042, 0043 et 0044 |
| [0042](0042-partager-temporairement-un-espace-entre-beta-testeurs.md) | Partager temporairement un même espace entre les bêta-testeurs | Terminée par 0047 |
| [0043](0043-sauvegarder-la-base-chiffree-chez-scaleway.md) | Sauvegarder la base, chiffrée, chez Scaleway | Acceptée |
| [0044](0044-servir-chess-manager-sur-son-sous-domaine.md) | Servir Chess Manager sur son propre sous-domaine | Acceptée |
| [0045](0045-annotations-ecrites-dans-le-pgn.md) | Les annotations d'une partie saisie sont écrites dans son PGN | Acceptée |
| [0046](0046-priorite-aux-utilisateurs-et-report-de-la-mise-en-ligne.md) | Reporter la mise en ligne et donner la priorité aux utilisateurs | Acceptée, précisée par 0050 |
| [0047](0047-identifier-les-utilisateurs-et-donner-un-proprietaire-aux-parties.md) | Identifier les utilisateurs et donner un propriétaire à chaque partie | Acceptée |
| [0048](0048-joueur-compte-et-visibilite-des-parties.md) | Distinguer joueur et utilisateur, et donner une visibilité aux parties | Proposée |
| [0049](0049-louer-le-serveur-chez-pulseheberg.md) | Louer le serveur chez PulseHeberg | Proposée |
| [0050](0050-reprendre-la-mise-en-ligne.md) | Reprendre la mise en ligne | Acceptée |
| [0051](0051-freiner-les-essais-de-connexion.md) | Freiner les essais de connexion répétés | Acceptée |
| [0052](0052-l-architecte-coordonne-les-agents.md) | L'architecte coordonne les agents | Acceptée |
| [0053](0053-reprendre-les-clubs-et-les-competitions.md) | Reprendre les slices des clubs et des compétitions | Acceptée |
