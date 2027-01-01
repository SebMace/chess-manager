# Analyse : la première vertical slice Identity & Access

Analyse du 1er janvier 2027. La décision elle-même est l'ADR 0047 et le découpage est dans
`docs/slices.md` ; les deux sont rédigés mais pas encore publiés sur `main`. Cette page ajoute les
constats sur le code et les protections à vérifier.

## Constats sur `main`

- Aucune authentification. Le back-end n'écoute que `127.0.0.1` ; le déploiement, non ouvert, met un
  mot de passe sur le proxy.
- La table `game` n'a que `id` et `pgn`.
- `KeptGames` porte sur toutes les parties : `keep`, `all`, `pgnOf`, `rewrite`, `delete`.
- Cas d'usage concernés : `keepgame`, `keptgames`, `addvariation`, `deletegame`. La PR 54 (ouverte)
  ajoute `commentmove` et `judgemove`, qui réécrivent aussi des parties.
- Les clubs, personnes et membres sont lisibles et modifiables par qui joint l'API.

## Découpage

| # | Livraison | Démontre |
|---|---|---|
| 1 | *Create an account* | un compte créé à la main, mot de passe jamais conservé en clair |
| 2 | *Sign in and sign out* | rien n'est accessible sans connexion |
| 3 | Chacun ses parties, avec la migration | personne ne voit ni ne change les parties d'un autre |

Les slices 2 et 3 sont nécessaires avant tout bêta-testeur.

## Protections

| Sujet | Disposition |
|---|---|
| Mots de passe | `DelegatingPasswordEncoder` de Spring Security |
| Session | côté serveur ; cookie `HttpOnly`, `SameSite`, `Secure` en déploiement ; identifiant renouvelé à la connexion ; expiration à fixer |
| CSRF | protection de Spring Security, jeton lu par Angular, y compris à la connexion et à la déconnexion |
| CORS | aucun à ouvrir : front et API ont la même origine, par le proxy de développement comme par Caddy |
| XSS | Angular échappe par défaut ; interdire `innerHTML` sur noms et commentaires ; envisager une Content-Security-Policy avant mise en ligne |
| Essais répétés | absents de Spring Security : à construire ou confier au proxy, avant mise en ligne |
| Énumération | même réponse pour un compte inconnu et un mauvais mot de passe ; la partie d'un autre est « introuvable » |
| Secrets | aucun mot de passe dans Git ; la commande de création l'affiche une fois |
| HTTPS | assuré par Caddy |

## Preuve attendue

Des tests à deux utilisateurs, sur la persistance, les cas d'usage et l'API : pour **chaque**
opération sur une partie, appelée avec l'identifiant de la partie d'un autre, la réponse est
« introuvable » et la partie est intacte.

## Risques

- **Une opération oubliée.** La signature du port (`OwnerId` partout) la fait échouer à la
  compilation ; un filtre SQL faux, seuls les tests à deux utilisateurs le voient.
- **La PR 54.** Fusionnée avant la slice 3, ses deux opérations entrent dans l'isolation. Après, elles
  devraient la respecter d'emblée.
- **La migration.** Sauvegarde et comptage des parties avant et après ; la colonne reste facultative
  jusqu'au rattachement.
- **Les clubs.** Ils restent communs aux utilisateurs connectés : données fictives seulement, et à
  fermer dans l'application déployée.
