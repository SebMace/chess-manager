# 35. Analyser le code avec SonarQube Cloud

Date : 2026-12-27

## Statut

Acceptée

## Contexte

Nous voulons suivre la qualité du code (défauts, mauvaises pratiques, duplication) à chaque pull
request, pilotée par la CI GitHub Actions. Le scanner était configuré sans destination
([0012](0012-couverture-et-mutation-sans-seuil.md)). Le dépôt est public : SonarQube Cloud
l'analyse gratuitement, pull requests comprises.

## Décision

Nous analysons le code sur SonarQube Cloud, avec le scanner Maven, dans un seul projet pour le
back-end et le front-end. La couverture reste celle de JaCoCo, donc du back-end seul. La porte de
qualité de Sonar informe mais ne fait pas échouer la CI, comme pour la couverture et la mutation.

## Conséquences

- La CI a désormais un secret, `SONAR_TOKEN`, contrairement à ce que notait
  [0013](0013-ci-github-actions.md). Une pull request venue d'un fork n'est pas analysée.
- Le code et les résultats d'analyse sont publics sur un service tiers.
- Une panne de SonarQube Cloud fait échouer le job back-end, et retarde alors la publication des
  rapports sur Pages.
- La prise en charge de Java 26 par l'analyseur Java n'est pas annoncée par Sonar : à surveiller
  dans les avertissements de l'analyse.
- La couverture du front-end demanderait une dépendance de plus ; elle n'est pas mesurée.

## Options écartées

- **Un serveur SonarQube à nous** : une machine à louer et à maintenir, et l'édition gratuite
  n'analyse que `main`.
- **Un serveur sur un poste personnel avec un runner auto-hébergé** : sur un dépôt public, une
  pull request d'un inconnu pourrait exécuter du code sur ce poste.
- **Les rapports bitegarden** (400 € par an) : à reconsidérer si le tableau de bord ne suffit pas.
