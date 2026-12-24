# SAFAD Sales and Warehouse System

A Java desktop application with a JavaFX interface and MySQL data access for products, clients, suppliers, purchasing, sales, inventory, and warehouse transfers. A legacy Swing interface is retained.

## Explore the implementation

- `src/ui/fx/`: JavaFX pages and layout.
- `src/dao/`: SQL data-access classes.
- `src/model/`: domain models.
- `database/`: schema and sample-data scripts.
- `JAVAFX_SETUP.md`: existing JDK, JavaFX, and Windows launcher instructions.

`Main` starts the JavaFX application; `LegacySwingMain` starts the older interface. The project uses a plain Java/IntelliJ layout rather than Maven or Gradle.

## Status and setup limits

The source contains a database connection configured in `src/db/DBConnection.java`. Configure a dedicated local development database before attempting to run the application; do not reuse committed credentials or expose this configuration publicly as a service. Review SQL scripts before executing them.

The profile review inspected source and documentation but did not launch the application or verify database behavior. No automated CI is configured. Generated classes, IDE metadata, and a JDBC binary are currently tracked. A reproducible build, credential configuration outside source, data/asset provenance review, and automated checks are priorities before featuring this project prominently.

See [JavaFX setup](JAVAFX_SETUP.md). This README documents the existing implementation without changing its code or history.
