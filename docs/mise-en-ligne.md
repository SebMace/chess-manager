# Mettre Chess Manager en ligne

Tout ce qui reste à faire : commander, pointer le domaine, lancer une commande. Comptez surtout
l'attente de la livraison du serveur et de la prise en compte du domaine.

## 1. Commander

| Quoi | Choix | Prix relevé le 30 décembre 2026, à confirmer |
|---|---|---|
| Domaine `sebastienmace.fr` | OVHcloud | 4,99 € HT la première année, puis 7,79 € HT par an |
| Serveur | OVHcloud VPS-1 (2 vCœurs, 4 Go), en France, **Ubuntu 24.04** | 3,81 à 4,49 € HT par mois |

À la commande du serveur, ajoutez votre clé SSH si OVHcloud le propose.

## 2. Pointer le domaine vers le serveur

Dans la zone DNS du domaine, ajoutez un enregistrement **A** : sous-domaine `chess`, valeur
l'adresse IPv4 du serveur. N'ajoutez d'enregistrement AAAA pour `chess` que s'il porte l'adresse
IPv6 de ce serveur.

## 3. Fermer la porte du serveur

Le mot de passe reçu d'OVHcloud ne doit pas rester le seul rempart. Depuis votre ordinateur, avec
l'adresse et l'utilisateur reçus (`ubuntu` en général) :

```bash
ssh-keygen -t ed25519          # seulement si vous n'avez pas encore de clé
ssh-copy-id ubuntu@ADRESSE     # à la première connexion, changez le mot de passe reçu si on le demande
ssh ubuntu@ADRESSE             # doit entrer sans demander le mot de passe du serveur
```

Seulement quand la dernière commande fonctionne, refusez les mots de passe (gardez cette connexion
ouverte et essayez-en une seconde avant de la fermer) :

```bash
echo 'PasswordAuthentication no' | sudo tee /etc/ssh/sshd_config.d/00-no-password.conf
sudo systemctl reload ssh
```

## 4. Installer

Sur le serveur, en remplaçant `seb` par le nom que vous voulez pour votre accès :

```bash
git clone https://github.com/SebMace/chess-manager
sudo chess-manager/deploy/install.sh chess.sebastienmace.fr seb
```

La commande installe les outils, génère les secrets, construit l'application, la démarre, puis
affiche à la fin, **une seule fois**, votre mot de passe. Copiez-le dans votre gestionnaire. La
première construction prend quelques minutes.

Copiez aussi les secrets dans le gestionnaire : sans eux, les données d'un serveur ne se rouvrent pas
avec une nouvelle installation.

```bash
sudo cat chess-manager/deploy/.env chess-manager/deploy/users
```

Si le mot de passe est perdu, retirez votre ligne de `deploy/users`
(`sudo nano chess-manager/deploy/users`) et relancez la commande d'installation.

Ouvrez <https://chess.sebastienmace.fr> : le navigateur demande le nom et le mot de passe. Si le
certificat n'est pas encore là, le domaine n'est pas encore pris en compte. Attendez, puis relancez
le proxy, qui sinon réessaie de plus en plus rarement :

```bash
sudo docker compose -f chess-manager/deploy/compose.yaml restart proxy
```

## 5. Vérifier

Faites les contrôles de la section *Checks after the first deployment* du
[README](../README.md#checks-after-the-first-deployment).

## 6. Mettre en place les sauvegardes, avant d'inviter

Suivez la section *Backups* du [README](../README.md#backups) : vérification des tarifs de Scaleway,
clé de chiffrement, bucket, service d'alerte, puis le fichier `deploy/.env.backup` sur le serveur.
Relancez ensuite la commande d'installation : elle programme la sauvegarde de chaque nuit. Copiez `deploy/.env.backup` dans votre gestionnaire.

```bash
sudo chess-manager/deploy/backup.sh
sudo chess-manager/deploy/install.sh chess.sebastienmace.fr seb
```

Puis **restaurez une fois** une sauvegarde téléchargée depuis Scaleway, comme le décrit le README.

## 7. Inviter les testeurs

Une commande par personne ; elle affiche son mot de passe :

```bash
sudo chess-manager/deploy/add-user.sh prenom
```

Message à leur envoyer avec leur accès :

> Voici un accès à Chess Manager : https://chess.sebastienmace.fr
> C'est un essai entre quelques personnes, dans un espace **commun** : chacun voit, modifie et peut
> supprimer les parties des autres. N'y mettez **que des noms inventés**, jamais de vrais noms.

## Mettre à jour plus tard

Les correctifs du système s'installent seuls. Quand le fichier `/var/run/reboot-required` existe,
redémarrez avec `sudo reboot` : l'application repart seule. Pour mettre à jour l'application et les
images dont elle est construite :

```bash
sudo chess-manager/deploy/backup.sh          # si les sauvegardes sont en place
cd chess-manager && git pull
sudo deploy/install.sh chess.sebastienmace.fr seb
```
