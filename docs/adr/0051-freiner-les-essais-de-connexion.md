# 51. Freiner les essais de connexion répétés

Date : 2027-01-02

## Statut

Acceptée. Applique la condition de mise en ligne de
l'[0047](0047-identifier-les-utilisateurs-et-donner-un-proprietaire-aux-parties.md).

## Contexte

En ligne, n'importe qui peut essayer des mots de passe. Les mots de passe sont tirés au sort, mais
chaque essai coûte aussi du calcul au serveur.

## Décision

- Après **5 échecs** sur un même nom depuis la même adresse, aucun essai n'est admis pendant **15
  minutes** pour ce couple. La réponse est `429`, sans regarder le mot de passe, et l'écran le dit.
- Une connexion réussie remet le compte à zéro.
- Derrière le proxy, l'adresse est celle qu'il transmet ; celle qu'un visiteur prétend avoir est
  ignorée.
- Le compte des essais est en mémoire, comme les sessions.

## Conséquences

- Deviner un mot de passe depuis une adresse devient sans espoir.
- Un tiers qui essaie un nom depuis ailleurs ne bloque pas son propriétaire.
- Rien ne freine une même adresse essayant beaucoup de noms différents, ni un grand nombre
  d'adresses. Tant que le mot de passe du proxy est en place, seul qui le connaît peut essayer : à
  réexaminer avant de le retirer.
- Un redémarrage oublie le compte.

## Options écartées

- **Bloquer le nom, quelle que soit l'adresse** : un tiers pourrait empêcher quelqu'un de se
  connecter.
- **Un frein dans le proxy** : Caddy n'en fournit pas sans module ajouté, et il ne compterait que les
  requêtes, pas les échecs.
