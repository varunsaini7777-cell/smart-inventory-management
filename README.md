# Smart Inventory Management

A Java web app for managing stock, recording sales and reviewing inventory movements. Each sale keeps its original unit price, so a later price change leaves past revenue intact.

**Java 17 · Spring Boot 3.2.5 · Thymeleaf · MongoDB · Maven Wrapper**

## What you can do

| Page | Features |
| --- | --- |
| Dashboard | See today's sales, total units, stock value and items below their reorder levels. Switch the chart between quantity, price and value. |
| Inventory | Search by name or category, filter by stock status and sort by quantity or value. Select an item name to see its history. |
| Sell and restock | Preview the resulting balance and sale total. The server rejects overselling and conflicting updates. |
| Reports | Filter movements by item, category, event and time period. Review top sellers and export the filtered results as CSV. |
| Archive | Remove inactive items from current stock and restore them later with their previous quantity. |

## Run locally

Install a JDK 17 and start MongoDB on `localhost:27017`. The included Maven Wrapper downloads Maven and dependencies on the first run. Run the commands from the directory containing `pom.xml`.

If you have Docker, you can start a local MongoDB instance with this command. Skip it if MongoDB is already running.

```sh
docker run -d --name smart-inventory-mongo -p 127.0.0.1:27017:27017 -v smart-inventory-data:/data/db mongo:7.0
```

**Windows PowerShell**

```powershell
.\mvnw.cmd spring-boot:run
```

**macOS or Linux**

```sh
sh ./mvnw spring-boot:run
```

Open [the dashboard](http://localhost:8080/). Press Ctrl+C in the terminal to stop the application. On Windows, `run-dev.cmd` can also choose a free port and print the URL.

## Try a sale

1. Add a USB cable in the Accessories category with 10 units at ₹250 each. Set the alert threshold to 5.
2. Sell 6 units. The dashboard should show ₹1,500 in additional revenue and flag the 4 remaining units.
3. Restock 8 units. The balance should rise to 12 and the alert should clear.
4. Open Reports, search for USB cable and download the CSV. The sale and restock appear as separate movements.

## Configuration

Set environment variables in your shell or IDE before starting the app. Spring Boot reads them through [application.properties](src/main/resources/application.properties).

| Variable | Default | Purpose |
| --- | --- | --- |
| `MONGODB_URI` | `mongodb://localhost:27017/inventorydb` | MongoDB connection string |
| `MONGODB_DATABASE` | `inventorydb` | Database name. Set this too when choosing another database. |
| `PORT` | `8080` | HTTP port |

Keep credentials outside the repository. The app has no sign-in or access controls. Run it in a trusted local environment.

## Build and test

The integration tests require MongoDB at `localhost:27017`. They use a randomly named test database and drop it after each test. An application-level `MONGODB_URI` override does not change the test connection.

| Platform | Run tests and build the executable JAR |
| --- | --- |
| Windows PowerShell | `.\mvnw.cmd verify` |
| macOS or Linux | `sh ./mvnw verify` |

```sh
java -jar target/SmartInventoryManagement-0.0.1-SNAPSHOT.jar
```

[GitHub Actions](.github/workflows/build.yml) runs the verification build with Java 17 and a MongoDB service on pushes and pull requests.

## How stock changes work

```mermaid
flowchart LR
    A[Thymeleaf pages] --> B[Spring MVC controllers]
    B --> C[InventoryService]
    C --> D[(MongoDB)]
    D --> C
    C --> E[ReportController]
    E --> F[HTML reports and CSV]
```

Each document in `inventory_items` contains the current balance, a revision and its movement history. A conditional MongoDB update changes stock and appends the movement together. If another request has changed the revision, the user must review the latest balance and retry.

Reports use Indian rupees and India Standard Time. Existing items default to the General category and a reorder threshold of 5. Tracking begins with the first recorded change. The app cannot reconstruct earlier transactions.

## Project layout

- [Controllers](src/main/java/com/smartinventorymanagement/controller) handle forms, dashboards, reports and exports.
- [InventoryService](src/main/java/com/smartinventorymanagement/service/InventoryService.java) handles persistence and revision checks.
- [Templates](src/main/resources/templates/inventory) and [static assets](src/main/resources/static) provide the interface.
- [Integration tests](src/test/java/com/smartinventorymanagement/InventoryWorkflowTest.java) cover sales, historical prices, archive and restore, CSV filtering and stale updates.
