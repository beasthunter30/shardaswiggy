# Sharda Food Ordering

A 2023 Java console-based food-ordering learning project, revisited in December 2026. The original sample menu and restaurant CSVs remain unchanged. This revision focuses on portability, correct money arithmetic and predictable input handling.

## Run
From the repository root with Java 21 and Maven 3.9+:
```sh
mvn verify
java -jar target/sharda-food-ordering-0.2.0-SNAPSHOT.jar browse
java -jar target/sharda-food-ordering-0.2.0-SNAPSHOT.jar search fried rice
java -jar target/sharda-food-ordering-0.2.0-SNAPSHOT.jar quote 001 001:2 002:1
```
The example quote returns INR 660.00. Without arguments the app accepts commands interactively; type `quit` to exit. Set SHARDA_MENU_DIR to load a different directory instead of the repository's data folder.

## Design
`Catalog` validates the original headerless, comma-delimited data format (unquoted fields only), indexes IDs, filters names literally and computes immutable order quotes with BigDecimal. `App` handles the console. Repeated dish IDs are combined; invalid quantities, unknown dishes and cross-restaurant orders are rejected. There are no payments, real deliveries or invented order records.

## Roadmap
- Add persistent order lifecycle and inventory with transaction boundaries.
- Introduce a Spring Boot REST API around the domain layer.
- Add an original customer-facing UI and independently test concurrent inventory reservations.

These are future features, not implemented in this release.
