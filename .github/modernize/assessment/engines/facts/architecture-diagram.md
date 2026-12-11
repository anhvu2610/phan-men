# Architecture Diagram

Hai sơ đồ thể hiện web client Spring MVC, các ranh giới service, persistence
riêng và tương tác component chính của project.

## Application Architecture

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph ClientLayer["Client Layer"]
        aBrowser["Staff browser"]
    end
    subgraph WebLayer["Web Client Layer"]
        aWebClient["Spring MVC BFF and Thymeleaf"]
    end
    subgraph ServiceLayer["Business Services"]
        aMenu["Menu service"]
        aTables["Table service"]
        aOrders["Order service"]
    end
    subgraph StorageLayer["Database per service"]
        aMenuDb[("PostgreSQL menu database")]
        aTableDb[("PostgreSQL table database")]
        aOrderDb[("PostgreSQL order database")]
    end
    subgraph ExternalLayer["Optional external systems"]
        aPayment["Payment provider sandbox future"]
        aNotify["Email and SMS future"]
    end

    aBrowser -->|"HTTPS HTML forms"| aWebClient
    aWebClient -->|"REST menu queries"| aMenu
    aWebClient -->|"REST table queries"| aTables
    aWebClient -->|"REST order commands"| aOrders
    aOrders -->|"resolve current item price"| aMenu
    aMenu -->|"JPA and Flyway"| aMenuDb
    aTables -->|"JPA and Flyway"| aTableDb
    aOrders -->|"JPA and Flyway"| aOrderDb
    aOrders -.->|"adapter extension point"| aPayment
    aOrders -.->|"adapter extension point"| aNotify
```

### Technology Stack Summary

| Layer | Technology | Version | Purpose |
|---|---|---|---|
| Client | Spring MVC and Thymeleaf | Spring Boot 3.5.7 | Server-rendered staff console |
| Services | Java and Spring Boot | Java 25, Boot 3.5.7 | Independent REST services |
| Persistence | Spring Data JPA and Hibernate | Boot managed | Relational persistence |
| Database | PostgreSQL | 16 local | One logical database per service |
| Schema | Flyway | Boot managed | Versioned schema changes |
| Tests | JUnit, MockMvc and H2 | Boot managed | API behavior and persistence tests |

### Data Storage & External Services

Menu, table and order data are isolated in `restaurant_menu`,
`restaurant_tables` and `restaurant_orders`. Local Compose runs these logical
databases in one PostgreSQL instance; production should use independently
managed databases/credentials. No external provider is called in the MVP.
Payment and notification adapter extension points are documented but inactive.

### Key Architectural Decisions

- The web client is a Spring MVC BFF, not a JavaScript SPA; browser assets are
  plain HTML, CSS and native form submissions.
- Services own their data; cross-service references are identifiers, never
  foreign keys or direct database reads.
- The order service snapshots menu name and authoritative price at creation.

## Component Relationships

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    subgraph cPresentation["Presentation"]
        cDashboard["DashboardController"]
        cTemplate["Thymeleaf templates"]
        cRestControllers["REST controllers"]
    end
    subgraph cBusiness["Business Logic"]
        cMenuService["MenuItemService"]
        cTableService["DiningTableService"]
        cOrderService["OrderService"]
        cPersistenceService["OrderPersistenceService"]
        cPaymentResolver["PaymentProcessorResolver"]
        cFactories["Payment processor factories"]
    end
    subgraph cData["Data Access"]
        cMenuRepo["MenuItemRepository"]
        cTableRepo["DiningTableRepository"]
        cOrderRepo["OrderRepository"]
        cEntities["JPA entities"]
    end
    subgraph cInfrastructure["Infrastructure"]
        cClients["RestClient adapters"]
        cFlyway["Flyway migrations"]
        cProblem["Problem Detail handlers"]
        cDatabase["PostgreSQL databases"]
    end

    cDashboard -->|"renders with"| cTemplate
    cDashboard -->|"calls service APIs through"| cClients
    cRestControllers -->|"delegates to"| cMenuService
    cRestControllers -->|"delegates to"| cTableService
    cRestControllers -->|"delegates to"| cOrderService
    cOrderService -->|"resolves current menu item"| cClients
    cOrderService -->|"selects payment implementation"| cPaymentResolver
    cPaymentResolver -->|"creates processor through"| cFactories
    cMenuService -->|"queries"| cMenuRepo
    cTableService -->|"queries and updates"| cTableRepo
    cPersistenceService -->|"stores and loads"| cOrderRepo
    cMenuRepo -->|"maps"| cEntities
    cTableRepo -->|"maps"| cEntities
    cOrderRepo -->|"maps"| cEntities
    cEntities -->|"persisted by"| cDatabase
    cFlyway -->|"creates and evolves schema"| cDatabase
    cProblem -.->|"maps expected errors"| cRestControllers
```

### Component Inventory

| Component | Layer | Type | Responsibility |
|---|---|---|---|
| `DashboardController` | Presentation | MVC controller | Loads tables/menu and submits staff forms |
| REST controllers | Presentation | REST controller | Exposes versioned service contracts |
| `MenuItemService` | Business | Service | Lists available menu items and resolves IDs |
| `DiningTableService` | Business | Service | Reads and changes table status |
| `OrderService` | Business | Orchestrator | Resolves catalog prices and payment strategy |
| `OrderPersistenceService` | Business/Data | Transactional service | Builds and persists order aggregate |
| `PaymentProcessorResolver` | Business | Factory registry | Selects a payment processor factory |
| JPA repositories | Data Access | Spring Data | Isolates database queries |
| `RestClient` adapters | Infrastructure | HTTP clients | Calls menu, table and order APIs |
| Flyway migrations | Infrastructure | Schema migration | Creates service-owned tables |
| Problem Detail handlers | Infrastructure | Error mapping | Returns safe expected-error responses |
