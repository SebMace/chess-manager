# Installer une nouvelle version

Pour un serveur **déjà installé** (la première installation est décrite dans
[mise-en-ligne.md](mise-en-ligne.md)). Chaque version a un tag Git : `v1.0.0`, `v1.0.1`, etc.

Les commandes se tapent **sur le serveur**. Remplacez `v1.0.1` par la version à installer. La
construction prend quelques minutes, pendant lesquelles l'application peut être coupée.

## Installer la version

**1. Aller dans le dépôt et voir la version installée.** Notez-la : c'est celle du retour en arrière.

```bash
cd ~/chess-manager && git fetch --tags origin && git describe --tags
```

**2. Exporter la base.**

```bash
mkdir -p -m 700 ~/chess-manager-sauvegardes
```

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres pg_dump --username chess_manager --format custom chess_manager > ~/chess-manager-sauvegardes/avant-v1.0.1.dump
```

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres pg_restore --list < ~/chess-manager-sauvegardes/avant-v1.0.1.dump > /dev/null && echo "Export lisible"
```

**Sans « Export lisible », arrêtez-vous.**

**3. Installer.**

```bash
git checkout v1.0.1 && sudo deploy/install.sh chess.sebastienmace.fr seb
```

Git annonce un « detached HEAD » : c'est normal. La base, les secrets et les accès sont gardés.

**4. Vérifier** dans le navigateur : connectez-vous et ouvrez une de vos parties. Que
l'installation se termine sans erreur ne suffit pas.

## Revenir à la version précédente

Dans les exemples, on revient de `v1.0.1` à `v1.0.0`. Revenir en arrière retire aussi les correctifs
de la version quittée : `v1.0.0` ne freine pas encore les essais de connexion répétés.

D'abord :

```bash
cd ~/chess-manager && git diff --name-only v1.0.0 v1.0.1 -- src/main/resources/db/migration
```

- **Rien ne s'affiche** : la structure de la base n'a pas changé, le retour du code suffit (cas A).
- **Des fichiers s'affichent** : il faut aussi restaurer la base (cas B). Sans cela, l'ancienne
  version peut démarrer et afficher des erreurs.

### Cas A : le code seul

```bash
git checkout v1.0.0 && sudo deploy/install.sh chess.sebastienmace.fr seb
```

Vérifiez comme à l'étape 4. Si vos parties ne s'affichent pas, passez au cas B.

### Cas B : le code et la base

**Ce qui a été enregistré depuis l'export sera perdu.** L'export à utiliser est celui fait avant
d'installer la version que vous quittez, ici `avant-v1.0.1.dump`.

Vérifiez d'abord qu'il est lisible. **Sans « Export lisible », arrêtez-vous.**

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres pg_restore --list < ~/chess-manager-sauvegardes/avant-v1.0.1.dump > /dev/null && echo "Export lisible"
```

Puis, une commande à la fois, en vous arrêtant à la première erreur :

```bash
sudo docker compose -f deploy/compose.yaml stop backend proxy
```

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres dropdb --username chess_manager --force chess_manager
```

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres createdb --username chess_manager chess_manager
```

```bash
sudo docker compose -f deploy/compose.yaml exec -T postgres pg_restore --username chess_manager --dbname chess_manager --exit-on-error --single-transaction --no-owner < ~/chess-manager-sauvegardes/avant-v1.0.1.dump
```

```bash
git checkout v1.0.0 && sudo deploy/install.sh chess.sebastienmace.fr seb
```

Vérifiez comme à l'étape 4.

## Les exports

Ils ne sont **pas chiffrés** et restent sur le serveur : ils ne remplacent pas les sauvegardes
(étape 6 de [mise-en-ligne.md](mise-en-ligne.md)). Quand la nouvelle version vous convient,
supprimez les anciens, par exemple `rm ~/chess-manager-sauvegardes/avant-v1.0.1.dump`.

## Créer le tag d'une version

Avant d'installer une version, **depuis votre ordinateur**, dans le dépôt, une fois que tout ce
qu'elle contient est fusionné dans `main` :

```bash
git fetch origin && git tag -a v1.0.1 -m "Version 1.0.1" origin/main && git push origin v1.0.1
```

Le dernier chiffre augmente à chaque version. Un tag publié ne se déplace plus : pour corriger,
créez le suivant.
