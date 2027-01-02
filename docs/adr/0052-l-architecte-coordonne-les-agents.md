# 52. L'architecte coordonne les agents

Date : 2027-01-02

## Statut

Acceptée. Précise [0039](0039-un-agent-par-bounded-context.md), sans la remplacer.

## Contexte

L'ADR 0039 donne un agent à chaque bounded context. L'agent `architecte` n'y intervient qu'à la
demande, ou avant la fusion d'une pull request à risque : un agent peut donc livrer sans que personne
ait vérifié ses frontières. Le Product Owner veut que les agents passent systématiquement par
l'architecte, que celui-ci les coordonne, et qu'ils travaillent en parallèle pendant des sessions de
six heures, la nuit. Il ne relit pas les pull requests.

Aucun événement métier n'existe encore dans le code (voir la
[context map](../domaine/context-map.md)). Le premier posera la question de sa portée : reste-t-il
dans son contexte, ou en informe-t-il un autre ?

## Décision

**Tout chantier d'un agent passe deux fois par l'architecte**, slice, évolution ou correction.

1. **Cadrage, avant le premier test RED.** L'architecte consulte `vsa-slicer` et découpe le travail
   en vertical slices. Il désigne l'agent et le bounded context, le périmètre, les contrats et
   composants partagés touchés, les numéros de migration et d'ADR, et l'ordre de fusion avec les
   chantiers en cours.
2. **Verdict, avant la fusion.** Il compare la pull request au cadrage : conforme, à corriger, ou
   décision à prendre. L'agent corrige, puis redemande un verdict.

Le cadrage et le verdict sont proportionnés au chantier : quelques lignes suffisent à une petite
correction. Ils sont écrits dans la pull request.

**Ses critères** sont le DDD (`AGENTS.md` §9), le TDD (§5) et l'architecture hexagonale (§11).

**Il coordonne les agents.** Un agent qui a besoin d'un autre contexte, d'un contrat ou d'un
composant partagé s'adresse à l'architecte, qui dit quel agent fait quoi et dans quel ordre.

**Une session se déroule ainsi :**

1. Avant le lancement, chaque agent présente son backlog au Product Owner.
2. Les agents travaillent en parallèle, un chantier par contexte, chacun dans son worktree. Pendant
   une session, cette règle remplace « une pull request à la fois » (§18.1) ; l'architecte fixe
   l'ordre de fusion et réserve les numéros de migration et d'ADR.
3. Un agent note ses questions dans `docs/questions/<contexte>.md` et les soumet à l'architecte, qui
   juge leur pertinence. Celles qui reviennent au Product Owner l'attendent : l'agent passe à un
   travail qui n'en dépend pas.
4. À la fin, chaque agent remet au Product Owner le bilan de son contexte : livré, en cours,
   questions.

**Il juge la portée de chaque Domain Event**, au cadrage :

| Question | Événement interne | Événement d'intégration |
|---|---|---|
| Qui réagit ? | seulement son propre contexte | au moins un autre contexte, pour un cas d'usage réel |
| Que contient-il ? | les types du domaine | un contrat minimal, sans aucun type du domaine émetteur |
| Qui peut en dépendre ? | le contexte émetteur seul | l'adaptateur anticorruption du contexte qui le reçoit |
| Peut-il changer ? | librement | avec l'accord de l'architecte, comme tout contrat |

- Un événement est **interne par défaut**. Il ne franchit jamais la frontière tel quel : l'émetteur
  le traduit en événement d'intégration.
- Si l'autre contexte a seulement besoin de lire une donnée, un port de lecture suffit, sans
  événement.
- Un événement d'intégration s'inscrit dans la context map. Il n'impose ni Kafka ni Event Sourcing.

**Le Product Owner décide.** L'architecte reste en lecture seule : il ne code pas, ne fusionne pas et
ne tranche aucune décision structurante (§3.2). Il ne bloque que pour un défaut de correction ou de
sécurité, ou une frontière franchie.

**Aucune fusion pendant la nuit.** Pour la première session, les pull requests restent ouvertes jusqu'à
l'accord du Product Owner au réveil, donné d'après les bilans. La règle des sessions suivantes se
décidera après cet essai.

## Conséquences

- `AGENTS.md` (§3.2) interdit de déléguer à un autre agent sans demande explicite. Il recevra une
  exception permanente, limitée au cadrage et au verdict de l'architecte.
- Pendant une session, chaque agent peut créer sa branche, y pousser ses commits et ouvrir sa pull
  request (`AGENTS.md` §18.2).
- Les fiches des agents et le modèle de pull request rappellent ces deux passages.
- Chaque chantier coûte deux passages de plus, même petit.
- Une slice qui dépend d'une pull request encore ouverte attend la session suivante.
- Le contrat Pact et `docs/slices.md` sont communs à tous : ils seront les premières sources de conflit
  entre chantiers parallèles.
- Rien ne force techniquement ces passages : le modèle de pull request les rend visibles, et
  ArchUnit ne vérifie que les dépendances.

## Options écartées

- **L'architecte à la demande** (situation actuelle) : un oubli suffit pour qu'un écart passe.
- **L'architecte lance lui-même les agents** : le Product Owner suivrait moins bien les étapes RED et
  GREEN, motif déjà retenu par l'ADR 0039.
- **L'architecte modifie le code** : il relirait son propre travail.
- **Tout Domain Event visible des autres contextes** : le modèle interne deviendrait un contrat.
