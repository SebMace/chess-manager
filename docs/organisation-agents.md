# Travailler avec les agents

La décision est l'[ADR 0039](adr/0039-un-agent-par-bounded-context.md). Les contextes et leurs
contrats sont dans la [context map](domaine/context-map.md).

## Qui fait quoi

| Rôle | Agent | Écrit du code |
|---|---|---|
| Product Owner | toi : priorités, arbitrages, fusion, déploiement | |
| Cohérence, contrats, conflits, PR à risque | `architecte` | non |
| Découpage | `vsa-slicer` | non |
| Chess Moves | `chessmoves` | oui |
| Club Management | `club-management` | oui |
| Team Competition | `competition` | oui |
| Comptes | `accounts`, à créer avec sa première slice (ADR 0047) | oui |

Player Directory aura son agent avec sa première slice (ADR 0048). Aucun pour Calendar ni Chess
Training : il n'y a pas de contexte.

## Un chantier

Une tâche, une session, un worktree `../chess-manager-<sujet>`, une branche, une pull request. Un
seul chantier à la fois par défaut (`AGENTS.md` §18.1). Rien n'est fusionné ni déployé sans toi.

```bash
git worktree add -b feat/<sujet> ../chess-manager-<sujet> origin/main
```

```bash
cd ../chess-manager-<sujet> && claude --agent chessmoves
```

## Depuis le téléphone

Vérifié dans la documentation de Claude Code le 1er janvier 2027, pas essayé sur ce dépôt.

### Suivre une session qui tourne sur le Mac (Remote Control)

- Disponible avec un abonnement Claude (pas avec une clé d'API).
- Dans l'application de bureau : activer Remote Control pour la session (colonne à droite de la
  conversation, ou `/remote-control`). En terminal : `claude remote-control`.
- Dans l'application Claude du téléphone, onglet Code : envoyer des messages, répondre aux demandes
  de permission, joindre des photos.
- **Le Mac doit rester allumé et éveillé**, avec Claude ouvert.
- Notifications : les activer dans `/config` et autoriser celles de l'application sur le téléphone.

[Documentation](https://code.claude.com/docs/en/remote-control.md)

### Lancer un travail quand le Mac est éteint (session cloud)

- Demande de connecter GitHub à Claude (application GitHub de Claude).
- La session clone le dépôt depuis GitHub : ce qui n'est pas poussé n'existe pas pour elle.
- La documentation annonce Docker dans l'environnement ; **Testcontainers avec PostgreSQL 18 reste à
  essayer** avant de s'y fier.
- Elle partage les limites d'usage de l'abonnement.

[Documentation](https://code.claude.com/docs/en/claude-code-on-the-web.md)
