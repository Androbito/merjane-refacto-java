### Consignes: 
* Ignorez les migrations BDD
* Ne pas modifier les classes qui ont un commentaire: `// WARN: Should not be changed during the exercise
`
* Pour lancer les tests (depuis le sous-répertoire `api`) :
  * unitaires: `mvnw test`
  * integration: `mvnw integration-test`
  * tous: `mvnw verify`

---

## Refactoring notes

Objectif : rendre le traitement d'une commande lisible et extensible **sans changer le comportement observable**.

### Démarche

1. **Tests de caractérisation d'abord** (`OrderProcessingIntegrationTests`) : 14 scénarios de bout en bout
   (HTTP → base H2) qui figent le comportement actuel de chaque type de produit, y compris les cas limites
   de dates. Ils sont restés verts à chaque étape du refactoring.
2. **Séparation des couches** : le contrôleur ne fait plus que traduire HTTP ↔ cas d'usage ; `OrderService`
   orchestre ; la logique métier est dans le domaine.
3. **Une stratégie par type de produit** (`services/implementations/stock`) : `ProductStockHandler` est
   implémenté par `NormalProductStockHandler`, `SeasonalProductStockHandler`, `ExpirableProductStockHandler`.
   `OrderService` choisit le handler via l'enum `ProductType`. Ajouter un type = ajouter une classe.
4. **Règles métier dans l'entité** : `Product.hasStock()`, `isInSeason(today)`, `restockLandsAfterSeason(today)`,
   `isExpired(today)`… Les handlers se lisent comme le cahier des charges.
5. **Horloge injectée** (`java.time.Clock`) : plus de `LocalDate.now()` dans le code métier, les règles de dates
   sont testées unitairement avec une date fixe.

### Structure

```
controllers/OrderController            HTTP uniquement
services/implementations/OrderService  charge la commande, délègue chaque produit à son handler
services/implementations/stock/        une stratégie par type (NORMAL, SEASONAL, EXPIRABLE)
entities/Product                       règles de stock / saison / expiration
entities/ProductType                   types connus
config/ClockConfiguration              horloge système
```

### Comportements existants volontairement conservés

Ils sont couverts par des tests et commentés dans le code ; ils seraient à arbitrer avec le métier avant d'être changés :

- Un produit **EXPIRABLE en rupture mais non périmé** déclenche une notification d'expiration (et non de délai).
- Les bornes de saison sont **exclusives** : le jour de début et le jour de fin sont hors saison.
- Un produit **SEASONAL avant sa saison** est notifié « indisponible » mais son stock n'est pas remis à zéro.
- Un produit **NORMAL en rupture avec `leadTime = 0`** ne déclenche aucune notification.
- Les produits d'un **type inconnu** sont ignorés.
- Une commande inexistante lève une exception (HTTP 500), comme avant.

### Tests

Depuis `api/` : `./mvnw test` (unitaires : handlers, `OrderService`, `Product`), `./mvnw integration-test`,
`./mvnw verify` (tout + couverture JaCoCo ≥ 80 %).

