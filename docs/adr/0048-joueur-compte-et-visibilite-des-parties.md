# 48. Distinguer joueur et utilisateur, et donner une visibilité aux parties

Date : 2027-01-01

## Statut

Proposée. Les règles viennent du Product Owner. Elle amende l'ADR 0047 (propriétaire des parties,
pas encore publiée), qui excluait tout partage.

## Contexte

Un utilisateur peut être un joueur, par exemple un joueur de club : son compte doit pouvoir le
désigner. Un joueur peut aussi n'avoir aucun compte ni aucun club. Les parties ne sont pas seulement
privées : un club veut partager les siennes, et certaines sont publiques.

## Décision

**Trois notions.** `User` se connecte, `Player` joue, `Person` est connue d'un club. Un compte peut
désigner un joueur ; aucun n'implique l'autre.

**Un contexte Player Directory.** Un joueur existe sans club ni compte. Club, licence, identifiants
FIDE et FFE sont des faits qui se cumulent. Il est créé avec sa première slice, la désignation d'un
joueur par un utilisateur, et reste minimal : un identifiant et un nom.

**Désignation validée.** L'utilisateur déclare « je suis ce joueur ». La déclaration n'a aucun effet
tant que l'administrateur de l'application ne l'a pas validée.

**Visibilité d'une partie conservée.**

| Visibilité | Qui la voit |
|---|---|
| `private` (par défaut) | le propriétaire |
| `protected` | le propriétaire et les membres de son club |
| `public` | tout utilisateur connecté |

Seul le propriétaire modifie, annote et supprime. Il est le seul commentateur.

**Pour `protected`**, « le club du propriétaire » est celui dont le joueur validé du propriétaire est
membre pour la saison courante. Sans joueur validé ou sans club, la partie se comporte comme privée.

**`chessmoves` reste indépendant.** Il porte le propriétaire et la visibilité. Il demande par un port
quels propriétaires partagent le club du lecteur ; l'adaptateur, dans `infrastructure`, interroge les
comptes et le club. Il n'importe aucun autre contexte.

## Conséquences

- La première isolation (ADR 0047) ne change pas : tout est privé. La visibilité vient ensuite, sans
  rien ouvrir par défaut.
- Une partie d'autrui non visible reste « introuvable ».
- Une partie `protected` change de lecteurs quand le propriétaire change de club.
- Une partie visible par d'autres montre le nom de son adversaire : à inscrire au registre des
  traitements, et noms fictifs jusqu'à nouvel ordre.
- Relier `Player` et la `Person` d'un club demandera une migration de Club Management, décidée avec la
  slice qui en a besoin.

## À confirmer

- Le lien à un joueur permet de « retrouver mes parties » : les parties visibles où je joue, jamais
  les parties privées d'un autre.
- Qui rattache un camp d'une partie à un joueur : le propriétaire.
- Quels droits sur le club découlent du lien.

## Options écartées

- **Le compte désigne la `Person` d'un club** : un joueur sans club n'aurait pas d'identité.
- **Joueur de partie et membre de club séparés** : la même personne aurait deux identités à maintenir.
- **Partie publique sans compte** : des noms réels exposés sur internet.
- **Plusieurs analyses par partie** : pas de besoin tant que le propriétaire est seul commentateur.
