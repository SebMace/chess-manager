## Ce qui change

<!-- Le comportement livré, en langage métier. -->

## Passage par l'architecte (ADR 0052)

- Cadrage (contexte, périmètre, contrats, numéros réservés) :
- Verdict (conforme, à corriger, ou décision à prendre) :

## Vérifications

- [ ] RED constaté, puis GREEN
- [ ] `mvn clean verify`
- [ ] Front : `rm -rf pacts && npm test -- --watch=false`, puis `npm run build`
- [ ] Documentation et `docs/slices.md` à jour ; ADR si une décision a été prise
- [ ] Composants partagés modifiés (les nommer, ou « aucun ») :
- [ ] Autres chantiers en cours et ordre de fusion (ou « aucun ») :
