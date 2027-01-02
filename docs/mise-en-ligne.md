# Mettre Chess Manager en ligne

Serveur chez **PulseHeberg**, nom de domaine chez **OVHcloud**. Suivez les étapes dans l'ordre et ne
passez à la suivante que lorsque la ligne **Fait quand** est vraie.

Si vous vous faites aider par un assistant en ligne, ne lui donnez **jamais** un mot de passe, une clé
privée, ni le contenu de `deploy/.env`, `deploy/.env.backup` ou `deploy/users`. Relisez une sortie
avant de la coller.

Dans les commandes, remplacez `ADRESSE` par l'adresse IPv4 du serveur, `UTILISATEUR` par
l'utilisateur reçu de PulseHeberg (`root` ou `ubuntu`) et `seb` par le nom voulu pour votre accès.

## 1. Commander le serveur

[VPS ECO-8](https://pulseheberg.com/fr/cloud/vps-economy) : 4 vCPU, 8 Go, 80 Go NVMe, en France,
**Ubuntu 24.04**, 6 € TTC par mois (relevé le 1er janvier 2027). Le domaine `sebastienmace.fr` est
déjà acheté chez OVHcloud.

- Avant de payer, vérifiez le prix et la durée d'engagement affichés : la page annonce « sans
  engagement », les conditions particulières renvoient à la durée portée sur la facture.
- Ajoutez votre clé SSH si le formulaire le propose.
- Les snapshots ne sont pas inclus, et PulseHeberg ne garantit aucune sauvegarde : les vôtres
  (étape 6) sont les seules sur lesquelles compter. À la résiliation, les données sont perdues.

**Fait quand** vous avez reçu l'adresse IPv4, l'utilisateur et le mot de passe du serveur.

## 2. Pointer le domaine vers le serveur

Chez OVHcloud, dans la zone DNS de `sebastienmace.fr`, ajoutez un enregistrement **A** : sous-domaine
`chess`, valeur `ADRESSE`. N'ajoutez **pas** d'enregistrement AAAA pour `chess`.

Sur votre ordinateur :

```bash
dig +short A chess.sebastienmace.fr
```

```bash
dig +short AAAA chess.sebastienmace.fr
```

**Fait quand** la première commande répond `ADRESSE` et la seconde ne répond rien. Cela peut prendre
quelques heures. N'installez pas avant : le certificat HTTPS ne pourrait pas être délivré.

## 3. Fermer la porte du serveur

Le mot de passe reçu ne doit pas rester le seul rempart. Sur votre ordinateur :

```bash
ssh-keygen -t ed25519
```

(seulement si vous n'avez pas encore de clé)

```bash
ssh-copy-id UTILISATEUR@ADRESSE
```

(changez le mot de passe reçu si la connexion le demande)

```bash
ssh UTILISATEUR@ADRESSE
```

Seulement quand la dernière commande entre **sans demander le mot de passe du serveur**, refusez les
mots de passe. Sur le serveur :

```bash
echo 'PasswordAuthentication no' | sudo tee /etc/ssh/sshd_config.d/00-no-password.conf
```

```bash
sudo systemctl reload ssh
```

```bash
sudo sshd -T | grep -E '^(passwordauthentication|kbdinteractiveauthentication) '
```

Gardez cette connexion ouverte et ouvrez-en une seconde avant de la fermer. Si vous restez dehors,
l'espace client de PulseHeberg propose une console VNC.

Le pare-feu de l'espace client n'est pas nécessaire : seuls SSH et le proxy écoutent depuis Internet.
Si vous l'activez, laissez entrer les ports TCP **22, 80 et 443**, et laissez le serveur sortir.

**Fait quand** les deux lignes affichées finissent par `no` et une seconde connexion fonctionne.

## 4. Installer

Sur le serveur :

```bash
sudo apt-get update && sudo apt-get install --yes git
```

```bash
git clone https://github.com/SebMace/chess-manager
```

```bash
sudo chess-manager/deploy/install.sh chess.sebastienmace.fr seb
```

La commande installe les outils, génère les secrets, construit l'application, la démarre, puis
affiche à la fin, **une seule fois**, votre mot de passe. Copiez-le dans votre gestionnaire. La
première construction prend quelques minutes. En cas d'échec, relancez-la : elle garde les secrets et
les accès déjà créés.

Copiez aussi les secrets dans le gestionnaire : sans eux, les données d'un serveur ne se rouvrent pas
avec une nouvelle installation.

```bash
sudo cat chess-manager/deploy/.env chess-manager/deploy/users
```

Si le mot de passe est perdu, retirez votre ligne de `deploy/users`
(`sudo nano chess-manager/deploy/users`) et relancez la commande d'installation.

L'application demande ensuite de se connecter avec un **compte**, distinct de cet accès. Créez le
vôtre ; son mot de passe s'affiche une seule fois, à copier aussi dans le gestionnaire :

```bash
sudo docker compose -f chess-manager/deploy/compose.yaml run --rm --no-deps backend --create-account=seb
```

**Fait quand** <https://chess.sebastienmace.fr> demande un nom et un mot de passe, puis affiche
l'écran de connexion et, une fois connecté, l'application. S'il n'y a pas de certificat, attendez quelques minutes et relancez le proxy :

```bash
sudo docker compose -f chess-manager/deploy/compose.yaml restart proxy
```

S'il n'y en a toujours pas, lisez les journaux du proxy :

```bash
sudo docker compose -f chess-manager/deploy/compose.yaml logs --tail 50 proxy
```

## 5. Vérifier

Depuis votre ordinateur, pas depuis le serveur :

| Vérification | Commande | Attendu |
|---|---|---|
| HTTP redirige | `curl -sI http://chess.sebastienmace.fr/chessmanager/api/games` | `308`, vers `https://` |
| Certificat valide, accès fermé | `curl -sI https://chess.sebastienmace.fr/chessmanager/api/games` | `401`, sans erreur de certificat |
| L'application demande de se connecter | `curl -s -o /dev/null -w '%{http_code}' -u seb https://chess.sebastienmace.fr/chessmanager/api/games` | `401` |
| Base fermée | `nc -zv -w 3 chess.sebastienmace.fr 5432` | pas de connexion |
| Back-end fermé | `nc -zv -w 3 chess.sebastienmace.fr 8080` | pas de connexion |

Puis, dans le navigateur, connectez-vous, saisissez une partie avec des noms inventés, conservez-la et rejouez-la.

**Fait quand** tout correspond.

## 6. Sauvegarder, avant d'inviter

Chaque nuit, la base est exportée, chiffrée et envoyée chez Scaleway, à Paris (ADR
[0043](adr/0043-sauvegarder-la-base-chiffree-chez-scaleway.md)). Confirmez d'abord les
[tarifs de Scaleway](https://www.scaleway.com/en/pricing/storage/).

### Préparer, une seule fois

1. **Sur votre ordinateur**, pas sur le serveur, créez la clé (sur macOS, `brew install age`) :

   ```bash
   age-keygen -o chess-manager-backup.key
   ```

   Rangez ce fichier dans votre gestionnaire de mots de passe et dans un autre endroit sûr. **Sans
   lui, aucune sauvegarde n'est lisible.** La ligne `public key: age1...` est ce que recevra le serveur.
2. Dans la console Scaleway, dans un projet à part : un bucket **privé** à Paris, le versionnage
   activé, et une règle de cycle de vie qui expire les versions courantes après 30 jours et les
   anciennes versions après 7 jours.
3. Une application IAM dont la politique ne contient que `ObjectStorageObjectsWrite`, sur ce projet,
   et une clé d'API pour elle.
4. Sur [healthchecks.io](https://healthchecks.io), un contrôle d'une période d'un jour, qui vous écrit
   par courriel.
5. **Sur le serveur**, créez le fichier des réglages :

   ```bash
   cd ~/chess-manager && sudo install -m 600 /dev/null deploy/.env.backup && sudo nano deploy/.env.backup
   ```

   ```
   BACKUP_URL=https://s3.fr-par.scw.cloud/VOTRE_BUCKET
   BACKUP_REGION=fr-par
   BACKUP_ACCESS_KEY=...
   BACKUP_SECRET_KEY=...
   BACKUP_RECIPIENT=age1...
   BACKUP_PING_URL=https://hc-ping.com/...
   ```

   Copiez aussi ce fichier dans votre gestionnaire.

### Activer

```bash
sudo ~/chess-manager/deploy/backup.sh
```

Il doit afficher `OK`, et le fichier apparaître dans le bucket. Puis programmez la sauvegarde de
chaque nuit :

```bash
sudo ~/chess-manager/deploy/install.sh chess.sebastienmace.fr seb
```

La commande doit afficher `Backups are scheduled every night.`

### Essayer l'alerte

```bash
cd ~/chess-manager && sudo docker compose -f deploy/compose.yaml stop postgres
```

```bash
sudo deploy/backup.sh
```

La commande échoue et un courriel d'alerte arrive. Redémarrez la base :

```bash
sudo docker compose -f deploy/compose.yaml up -d
```

### Restaurer une fois

Tant que la base ne contient que des essais, **effacez-la et reconstruisez-la** depuis une sauvegarde.
Téléchargez le dernier fichier depuis la console Scaleway, puis envoyez-le au serveur avec la clé
privée, depuis votre ordinateur :

```bash
scp chess-manager-DATE.dump.age chess-manager-backup.key UTILISATEUR@ADRESSE:
```

Sur le serveur, vérifiez d'abord que la clé ouvre la sauvegarde. **Si cette commande échoue,
arrêtez-vous.**

```bash
age --decrypt --identity ~/chess-manager-backup.key --output /dev/null ~/chess-manager-DATE.dump.age
```

```bash
cd ~/chess-manager && sudo docker compose -f deploy/compose.yaml stop backend proxy
```

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres dropdb --username chess_manager --force chess_manager
```

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres createdb --username chess_manager chess_manager
```

```bash
sudo deploy/restore.sh ~/chess-manager-DATE.dump.age ~/chess-manager-backup.key
```

```bash
sudo docker compose -f deploy/compose.yaml up -d
```

Vérifiez que votre partie d'essai est revenue, puis **retirez la clé privée du serveur** :

```bash
rm ~/chess-manager-backup.key ~/chess-manager-DATE.dump.age
```

Pour une vraie restauration, suivez
[Recovering the data](../README.md#recovering-the-data). Si le serveur a pu être piraté, ne lui
donnez jamais la clé : reconstruisez-en un neuf.

**Fait quand** l'alerte est arrivée et la partie d'essai est revenue.

## 7. Inviter les testeurs

Deux commandes par personne, son accès puis son compte ; chacune affiche un mot de passe :

```bash
sudo ~/chess-manager/deploy/add-user.sh prenom
```

```bash
sudo docker compose -f ~/chess-manager/deploy/compose.yaml run --rm --no-deps backend --create-account=pseudo
```

Message à leur envoyer avec leur accès et leur compte :

> Voici un accès et un compte pour Chess Manager : https://chess.sebastienmace.fr
> C'est un essai entre quelques personnes. Chacun ne voit que ses parties, mais qui administre le
> serveur peut lire toute la base. N'y mettez **que des noms inventés**, jamais de vrais noms.

Un mot de passe de compte perdu se remplace ; le nouveau s'affiche une seule fois :

```bash
sudo docker compose -f ~/chess-manager/deploy/compose.yaml run --rm --no-deps backend --renew-password=pseudo
```

Si quelqu'un d'autre connaît l'ancien, redémarrez aussi le back-end, ce qui déconnecte tout le monde :

```bash
sudo docker compose -f ~/chess-manager/deploy/compose.yaml restart backend
```

## Rattacher les parties conservées avant les comptes

Les parties conservées avant que chacun ait les siennes n'appartiennent à personne : elles restent en
base mais ne s'affichent plus. Après la mise à jour et la création de votre compte, **une seule fois** :

```bash
sudo ~/chess-manager/deploy/attach-games.sh seb
```

La commande exporte d'abord la base dans `deploy/`, compte les parties avant et après, puis les donne
au compte. Vérifiez vos parties dans l'application, puis supprimez le fichier exporté : il n'est pas
chiffré.

```bash
sudo rm ~/chess-manager/deploy/chess-manager-before-attaching-*.dump
```

## Mettre à jour plus tard

Les correctifs du système s'installent seuls. Quand le fichier `/var/run/reboot-required` existe,
redémarrez avec `sudo reboot` : l'application repart seule. Pour mettre à jour l'application et les
images dont elle est construite :

```bash
sudo ~/chess-manager/deploy/backup.sh
```

```bash
cd ~/chess-manager && git pull && sudo deploy/install.sh chess.sebastienmace.fr seb
```

Chaque semaine, regardez le bucket : le dernier fichier a au plus un jour.
