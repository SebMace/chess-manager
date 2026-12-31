# 44. Servir Chess Manager sur son propre sous-domaine

Date : 2026-12-31

## Statut

Acceptée. Remplace l'adresse choisie par
[0041](0041-heberger-chess-manager-sur-un-serveur-prive.md), dont le reste demeure.

## Contexte

L'ADR 0041 plaçait l'application à `www.sebastienmace.fr/chessmanager/`, à côté d'un futur site. Ce
site sera un blog WordPress. Deux applications sur la même origine ne sont pas isolées : un blog
compromis pourrait agir dans Chess Manager au nom d'une personne connectée.

## Décision

- Chess Manager est servi sur `https://chess.sebastienmace.fr/chessmanager/`.
- La racine de ce sous-domaine redirige vers l'application.
- `sebastienmace.fr` est réservé au futur blog.

## Conséquences

- Le navigateur isole l'application du blog.
- Le chemin `/chessmanager` reste un réglage de construction et du proxy : rien d'autre ne change.
- Un enregistrement DNS pour `chess` suffit avant la mise en ligne ; le domaine nu ne sert rien tant
  que le blog n'existe pas.
- Quand le blog viendra, le même Caddy servira les deux noms.

## Options écartées

- **Garder le chemin sur le site du blog** : même origine.
- **Servir à la racine du sous-domaine** : plus court à écrire, mais demande de modifier le proxy, la
  construction du front et les contrôles, sans bénéfice pour les utilisateurs.
