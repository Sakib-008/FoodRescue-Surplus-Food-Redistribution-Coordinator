# FoodRescue — System Design and UML

This document describes the design of FoodRescue with architecture and UML diagrams. Every diagram is written in
[Mermaid](https://mermaid.js.org), so GitHub renders it directly on this page; PNG exports of each diagram are in
[`docs/diagrams/`](diagrams/) for reports and slides. The diagrams are drawn from the actual source code (package
names, classes, statuses and transitions are the ones in `backend/src/main/java/com/foodrescue`).

| # | Diagram | Type |
|---|---|---|
| 1 | [System context](#1-system-context) | Architecture (C4 level 1) |
| 2 | [Deployment](#2-deployment-diagram) | UML deployment |
| 3 | [Layered architecture and modules](#3-layered-architecture-and-module-components) | UML component |
| 4 | [Use cases](#4-use-case-diagram) | UML use case |
| 5 | [Domain model](#5-domain-class-diagram) | UML class |
| 6 | [Database](#6-database-er-diagram) | ER |
| 7 | [State machines](#7-state-machine-diagrams) | UML state |
| 8 | [Sequence diagrams](#8-sequence-diagrams) | UML sequence |
| 9 | [Donation lifecycle](#9-activity-diagram--donation-lifecycle) | UML activity |
| 10 | [Design patterns](#10-design-pattern-class-diagrams) | UML class |
| 11 | [CI/CD and Git workflow](#11-cicd-pipeline-and-git-workflow) | Process / Git graph |

---

## 1. System context

Who uses FoodRescue and which external systems it talks to.

```mermaid
flowchart LR
  donor(["👤 Donor<br/>restaurant, shop, event"])
  recipient(["👤 Recipient<br/>charity, person in need"])
  volunteer(["👤 Volunteer"])
  admin(["👤 Admin"])

  subgraph fr["FoodRescue system"]
    app["FoodRescue web application<br/>React SPA + Spring Boot REST API"]
  end

  db[("PostgreSQL 16<br/>donations, requests, pickups,<br/>users, notifications")]
  gh["GitHub<br/>repository + Actions CI/CD"]
  mon["Prometheus + Grafana<br/>(monitoring)"]

  donor -- "post food, decide requests" --> app
  recipient -- "browse, request food" --> app
  volunteer -- "collect and deliver" --> app
  admin -- "manage users, reports" --> app
  app -- "JPA / Flyway" --> db
  gh -- "build, test, deploy" --> app
  mon -. "scrape /actuator/prometheus" .-> app
```

---

## 2. Deployment diagram

The same Docker image runs locally with Docker Compose, on **Render** (required deployment) and on **Azure Container
Apps** (second deployment). Each environment has its own PostgreSQL database.

```mermaid
flowchart TB
  user["🌐 Browser"]

  subgraph ghub["GitHub"]
    repo["Repository<br/>main · develop · feature/*"]
    actions["GitHub Actions<br/>Build and test → Deploy → Publish image"]
    ghcr[("GitHub Container Registry<br/>ghcr.io/sakib-008/foodrescue")]
  end

  subgraph render["Render (free)"]
    rweb["Web service «Docker»<br/>foodrescue (Spring Boot + SPA)<br/>health: /actuator/health"]
    rdb[("Render PostgreSQL<br/>foodrescue-db")]
  end

  subgraph azure["Azure for Students — East Asia"]
    aca["Container App «Docker»<br/>foodrescue · 0.5 vCPU / 1 GiB<br/>scale 0..1"]
  end
  neon[("Neon PostgreSQL 16<br/>Singapore, serverless")]

  subgraph local["Developer machine — docker compose"]
    lapp["app container :8080"]
    ldb[("db: postgres:16-alpine")]
    prom["prometheus :9090"]
    graf["grafana :3000"]
  end

  repo --> actions
  actions -- "deploy hook (main)" --> rweb
  actions -- "docker push (main)" --> ghcr
  ghcr -- "pull :latest" --> aca
  user -- HTTPS --> rweb
  user -- HTTPS --> aca
  rweb -- "JDBC" --> rdb
  aca -- "JDBC + SSL" --> neon
  lapp --> ldb
  prom -- scrape --> lapp
  graf --> prom
```

---

## 3. Layered architecture and module components

Every module follows **controller → service → repository → entity**, with DTOs at the API boundary. Modules talk to
each other only through the interfaces in `contract/` and through domain events. Colours show the owning member.

```mermaid
flowchart TB
  spa["React SPA (frontend/)<br/>pages per feature, shared UI kit, api() client"]

  subgraph sec["Security layer — Member 1"]
    filter["JwtAuthFilter"] --> secconf["SecurityConfig<br/>URL rules + @PreAuthorize"]
  end

  subgraph m1["Member 1 — platform"]
    authc["AuthController"] --> auths["AuthService / UserService"] --> userrepo[("UserRepository")]
    adminc["AdminController"] --> admins["AdminService / ReportService"]
    adapter["UserDirectoryAdapter"] --> userrepo
  end

  subgraph m2["Member 2 — donations"]
    donc["DonationController<br/>CategoryController"] --> dons["DonationService / CategoryService<br/>DiscoveryService / RecommendationService"] --> donrepo[("DonationRepository<br/>FoodCategoryRepository<br/>AllergenRepository")]
    inv["DonationInventoryServiceImpl"] --> donrepo
    exp["ExpiryScheduler → ExpiryService"] --> donrepo
  end

  subgraph m3["Member 3 — distribution"]
    reqc["RequestController<br/>PickupController<br/>NotificationController"] --> reqs["RequestService / PickupService<br/>NotificationService"] --> reqrepo[("RequestRepository<br/>PickupTaskRepository<br/>NotificationRepository")]
    listener["NotificationEventListener<br/>+ NotificationFactory"]
  end

  subgraph contract["contract/ (interfaces + events)"]
    ud{{"UserDirectory"}}
    dis{{"DonationInventoryService"}}
    ev{{"DomainEvent<br/>RequestSubmitted · RequestDecided ·<br/>PickupAssigned · PickupDelivered ·<br/>DonationExpiringSoon"}}
  end

  common["common/ — ApiResponse, ApiException,<br/>GlobalExceptionHandler, BaseEntity"]
  pg[("PostgreSQL")]

  spa -- "HTTPS + Bearer JWT" --> filter
  secconf --> authc & adminc & donc & reqc
  adapter -. implements .-> ud
  inv -. implements .-> dis
  reqs -- uses --> ud
  reqs -- uses --> dis
  reqs -- publishes --> ev
  exp -- publishes --> ev
  ev -- "AFTER_COMMIT" --> listener
  userrepo & donrepo & reqrepo --> pg

  classDef member1 fill:#dbeafe,stroke:#2563eb,color:#1e3a8a
  classDef member2 fill:#dcfce7,stroke:#16a34a,color:#14532d
  classDef member3 fill:#fef3c7,stroke:#d97706,color:#78350f
  class authc,auths,userrepo,adminc,admins,adapter,filter,secconf member1
  class donc,dons,donrepo,inv,exp member2
  class reqc,reqs,reqrepo,listener member3
```

---

## 4. Use case diagram

Use cases grouped by actor (all inside the FoodRescue system boundary). *Common* use cases are available to every
signed-in role; «include»/«extend» relations are written inside the use case they belong to.

```mermaid
flowchart LR
  donor(["👤 Donor"])
  recipient(["👤 Recipient"])
  volunteer(["👤 Volunteer"])
  admin(["👤 Admin"])
  anyone(["👤 Any signed-in user<br/>(all four roles)"])
  scheduler(["⏱ Scheduler (system)"])

  subgraph d["Donor"]
    direction LR
    d1(["Create / edit / delete donation"])
    d2(["View own donations"])
    d3(["Accept or reject request<br/>«include» reserve quantity, open pickup"])
  end
  subgraph r["Recipient"]
    direction LR
    r1(["Browse & filter donations"])
    r2(["View recommendations"])
    r3(["Request food quantity<br/>«include» check available & not expired"])
    r4(["Edit / cancel / remove request"])
  end
  subgraph v["Volunteer"]
    direction LR
    v1(["Accept or decline pickup"])
    v2(["Mark picked up / delivered"])
    v3(["View pickup history"])
  end
  subgraph ad["Admin"]
    direction LR
    a1(["Manage users & roles"])
    a2(["Manage food categories"])
    a3(["View statistics & export reports"])
  end
  subgraph common["Common"]
    direction LR
    c1(["Register / log in / log out"])
    c2(["Manage own profile"])
    c3(["Receive & read notifications"])
  end
  subgraph sch["System"]
    direction LR
    s1(["Expire donations & warn donors<br/>«extend» notifications"])
  end

  donor --> d
  recipient --> r
  volunteer --> v
  admin --> ad
  anyone --> common
  scheduler --> sch
```

---

## 5. Domain class diagram

JPA entities and enums. References across member modules are stored as ids (`donorId`, `donationId`, …) with real
foreign keys in the database, so no member's entity imports another member's entity.

```mermaid
classDiagram
  direction LR
  class BaseEntity {
    <<abstract>>
    Long id
    Instant createdAt
    Instant updatedAt
  }
  class User {
    String email
    String passwordHash
    String fullName
    String phone
    Role role
    String address
    Double lat
    Double lng
    boolean enabled
    int tokenVersion
    +invalidateTokens()
  }
  class Role {
    <<enumeration>>
    ADMIN
    DONOR
    RECIPIENT
    VOLUNTEER
  }
  class FoodCategory {
    String name
    List~Donation~ donations
  }
  class Allergen {
    String name
  }
  class Donation {
    Long donorId
    String foodName
    String description
    BigDecimal quantityTotal
    BigDecimal quantityAvailable
    String unit
    Instant expiryAt
    String pickupAddress
    Double lat
    Double lng
    Instant pickupFrom
    Instant pickupTo
    String storageConditions
    String allergenNotes
    DonationStatus status
    boolean expiryWarningSent
    +transitionTo(DonationStatus)
    +isExpiredAt(Instant) boolean
  }
  class DonationStatus {
    <<enumeration>>
    AVAILABLE
    RESERVED
    COMPLETED
    EXPIRED
    CANCELLED
    +canTransitionTo(next) boolean
  }
  class DonationRequest {
    Long donationId
    Long recipientId
    BigDecimal quantityRequested
    RequestStatus status
    String note
    +transitionTo(RequestStatus)
  }
  class RequestStatus {
    <<enumeration>>
    PENDING
    ACCEPTED
    REJECTED
    CANCELLED
    COMPLETED
  }
  class PickupTask {
    Long requestId
    Long volunteerId
    PickupStatus status
    Instant collectedAt
    Instant deliveredAt
    +transitionTo(PickupStatus)
  }
  class PickupStatus {
    <<enumeration>>
    OPEN
    ASSIGNED
    PICKED_UP
    DELIVERED
    CANCELLED
  }
  class Notification {
    Long userId
    NotificationType type
    String message
    boolean readFlag
    String refType
    Long refId
  }
  class NotificationType {
    <<enumeration>>
    REQUEST_SUBMITTED
    REQUEST_ACCEPTED
    REQUEST_REJECTED
    REQUEST_CANCELLED
    PICKUP_ASSIGNED
    PICKUP_DELIVERED
    DONATION_EXPIRING
  }

  BaseEntity <|-- User
  BaseEntity <|-- FoodCategory
  BaseEntity <|-- Allergen
  BaseEntity <|-- Donation
  BaseEntity <|-- DonationRequest
  BaseEntity <|-- PickupTask
  BaseEntity <|-- Notification
  User --> Role
  FoodCategory "1" <-- "*" Donation : category (many-to-one)
  Donation "*" --> "*" Allergen : allergens (many-to-many)
  Donation --> DonationStatus
  User "1" .. "*" Donation : donorId
  Donation "1" .. "*" DonationRequest : donationId
  User "1" .. "*" DonationRequest : recipientId
  DonationRequest "1" .. "0..1" PickupTask : requestId
  User "1" .. "*" PickupTask : volunteerId
  User "1" .. "*" Notification : userId
  DonationRequest --> RequestStatus
  PickupTask --> PickupStatus
  Notification --> NotificationType
```

---

## 6. Database ER diagram

Eight tables created by Flyway (`V1`, `V10`, `V20`, `V21`).

```mermaid
erDiagram
  users ||--o{ donations : "donor_id"
  food_categories ||--o{ donations : "category_id"
  donations ||--o{ donation_allergens : ""
  allergens ||--o{ donation_allergens : ""
  donations ||--o{ donation_requests : "donation_id"
  users ||--o{ donation_requests : "recipient_id"
  donation_requests ||--o| pickup_tasks : "request_id"
  users ||--o{ pickup_tasks : "volunteer_id"
  users ||--o{ notifications : "user_id"

  users {
    bigint id PK
    varchar email UK
    varchar password_hash
    varchar full_name
    varchar role
    boolean enabled
    int token_version
    float lat
    float lng
  }
  food_categories {
    bigint id PK
    varchar name UK
  }
  allergens {
    bigint id PK
    varchar name UK
  }
  donation_allergens {
    bigint donation_id PK, FK
    bigint allergen_id PK, FK
  }
  donations {
    bigint id PK
    bigint donor_id FK
    bigint category_id FK
    varchar food_name
    numeric quantity_total
    numeric quantity_available
    varchar unit
    timestamptz expiry_at
    timestamptz pickup_from
    timestamptz pickup_to
    varchar status
    boolean expiry_warning_sent
  }
  donation_requests {
    bigint id PK
    bigint donation_id FK
    bigint recipient_id FK
    numeric quantity_requested
    varchar status
    text note
  }
  pickup_tasks {
    bigint id PK
    bigint request_id FK, UK
    bigint volunteer_id FK
    varchar status
    timestamptz collected_at
    timestamptz delivered_at
  }
  notifications {
    bigint id PK
    bigint user_id FK
    varchar type
    text message
    boolean read_flag
    varchar ref_type
    bigint ref_id
  }
```

---

## 7. State machine diagrams

Each status enum owns its allowed transitions (`allowedNext()` / `requireTransitionTo()`, **State pattern**); any
other transition is rejected with `409 INVALID_STATUS_TRANSITION`.

### 7.1 Donation

```mermaid
stateDiagram-v2
  [*] --> AVAILABLE : donor creates donation
  AVAILABLE --> RESERVED : accepted requests reserve the last quantity
  RESERVED --> AVAILABLE : a cancellation releases quantity
  RESERVED --> COMPLETED : last accepted request delivered
  AVAILABLE --> EXPIRED : scheduler, expiry time passed
  RESERVED --> EXPIRED : scheduler, expiry time passed
  AVAILABLE --> CANCELLED : donor deletes
  RESERVED --> CANCELLED : donor deletes
  COMPLETED --> [*]
  EXPIRED --> [*]
  CANCELLED --> [*]
```

### 7.2 Donation request

```mermaid
stateDiagram-v2
  [*] --> PENDING : recipient requests a quantity
  PENDING --> ACCEPTED : donor accepts (quantity reserved, pickup opened)
  PENDING --> REJECTED : donor rejects
  PENDING --> CANCELLED : recipient cancels
  ACCEPTED --> CANCELLED : recipient cancels (quantity released, pickup cancelled)
  ACCEPTED --> COMPLETED : volunteer delivers
  REJECTED --> [*]
  CANCELLED --> [*]
  COMPLETED --> [*]
```

### 7.3 Pickup task

```mermaid
stateDiagram-v2
  [*] --> OPEN : request accepted
  OPEN --> ASSIGNED : volunteer accepts
  ASSIGNED --> OPEN : volunteer declines
  ASSIGNED --> PICKED_UP : volunteer collects food
  PICKED_UP --> DELIVERED : volunteer delivers
  OPEN --> CANCELLED : request cancelled
  ASSIGNED --> CANCELLED : request cancelled
  DELIVERED --> [*]
  CANCELLED --> [*]
```

---

## 8. Sequence diagrams

### 8.1 Login and an authenticated request (JWT, BCrypt, RBAC)

```mermaid
sequenceDiagram
  autonumber
  actor U as User (browser)
  participant AC as AuthController
  participant AS as AuthService
  participant UR as UserRepository
  participant JS as JwtService
  participant F as JwtAuthFilter
  participant SC as SecurityConfig / @PreAuthorize
  participant C as Any controller

  U->>AC: POST /api/auth/login {email, password}
  AC->>AS: login(request)
  AS->>UR: findByEmail(email)
  UR-->>AS: User
  AS->>AS: BCrypt.matches(password, passwordHash)
  AS->>JS: generate(user) — claims: sub, role, ver = tokenVersion
  JS-->>AS: JWT (HS256)
  AS-->>U: 200 {token, user}

  U->>F: GET /api/donations/mine  (Authorization: Bearer JWT)
  F->>JS: parse + verify signature and expiry
  F->>UR: load user, check enabled and tokenVersion == ver
  F->>SC: set Authentication (ROLE_DONOR)
  SC->>C: allowed? hasRole('DONOR')
  C-->>U: 200 ApiResponse{data}
  Note over F,SC: wrong role → 403, missing/invalid/revoked token → 401

  U->>AC: POST /api/auth/logout
  AC->>AS: logout(userId) → tokenVersion++
  Note over F: every token issued before logout now fails the ver check
```

### 8.2 Request food → accept → pickup opened (over-allocation protection + Observer)

```mermaid
sequenceDiagram
  autonumber
  actor R as Recipient
  actor D as Donor
  participant RC as RequestController
  participant RS as RequestService
  participant INV as DonationInventoryService
  participant DB as PostgreSQL
  participant PS as PickupService
  participant L as NotificationEventListener
  participant NF as NotificationFactory (+ Flyweight templates)

  R->>RC: POST /api/donations/{id}/requests {quantity}
  RC->>RS: create(recipientId, donationId, body)
  RS->>INV: getForRequest(donationId)
  INV-->>RS: DonationView (status, available, expiry)
  RS->>RS: reject if expired / unavailable / too much / duplicate
  RS->>DB: INSERT donation_request (PENDING)
  RS-)L: RequestSubmittedEvent (after commit)
  L->>NF: create(event) → notification for donor
  RC-->>R: 201 Created

  D->>RC: PATCH /api/requests/{id}/accept
  RC->>RS: accept(donorId, requestId)
  RS->>DB: SELECT request FOR UPDATE
  RS->>RS: PENDING → ACCEPTED (State)
  RS->>INV: reserve(donationId, quantity)
  INV->>DB: SELECT donation FOR UPDATE (row lock)
  alt quantity > available
    INV-->>RS: 409 INSUFFICIENT_QUANTITY → transaction rolled back
  else enough left
    INV->>DB: quantity_available -= quantity (RESERVED when 0)
    RS->>PS: createForRequest(requestId) → pickup OPEN
    RS->>DB: COMMIT
    RS-)L: RequestDecidedEvent(ACCEPTED) after commit
    L->>NF: notification for recipient
    RC-->>D: 200 OK
  end
```

### 8.3 Volunteer delivers → request and donation completed

```mermaid
sequenceDiagram
  autonumber
  actor V as Volunteer
  participant PC as PickupController
  participant PS as PickupService
  participant DB as PostgreSQL
  participant INV as DonationInventoryService
  participant L as NotificationEventListener

  V->>PC: PATCH /api/pickups/{id}/accept
  PC->>PS: accept → OPEN → ASSIGNED
  PS-)L: PickupAssignedEvent → volunteer, recipient, donor notified
  V->>PC: PATCH /api/pickups/{id}/picked-up
  PC->>PS: markPickedUp → PICKED_UP, collectedAt = now
  V->>PC: PATCH /api/pickups/{id}/delivered
  PC->>PS: markDelivered(volunteerId, taskId)
  PS->>DB: lock requests of the donation (ordered), then the pickup
  PS->>DB: pickup DELIVERED, request COMPLETED
  PS->>INV: getForRequest(donationId)
  alt no other ACCEPTED request and nothing left
    PS->>INV: markCompleted(donationId) → RESERVED → COMPLETED
  end
  PS-)L: PickupDeliveredEvent → recipient and donor notified
  PC-->>V: 200 OK
```

### 8.4 Scheduled expiry

```mermaid
sequenceDiagram
  participant S as ExpiryScheduler (@Scheduled)
  participant E as ExpiryService
  participant DB as PostgreSQL
  participant L as NotificationEventListener
  loop every check interval
    S->>E: runCycle()
    E->>DB: donations past expiry_at → EXPIRED
    E->>DB: donations expiring soon and not yet warned
    E-)L: DonationExpiringSoonEvent
    L->>DB: notifications for the donor and recipients with active requests
  end
```

---

## 9. Activity diagram — donation lifecycle

```mermaid
flowchart TD
  start([Start]) --> post["Donor posts donation<br/>(food, category, quantity, expiry,<br/>pickup window, allergens)"]
  post --> avail{{"Donation AVAILABLE"}}
  avail --> browse["Recipient browses / filters /<br/>gets recommendations"]
  browse --> req["Recipient requests a quantity"]
  req --> chk{"Expired, unavailable or<br/>more than available?"}
  chk -- yes --> refuse["Request refused (409)"] --> browse
  chk -- no --> pending["Request PENDING<br/>donor notified"]
  pending --> dec{"Donor decision"}
  dec -- reject --> rej["Request REJECTED<br/>recipient notified"] --> endA([End])
  dec -- accept --> res["Quantity reserved under row lock<br/>request ACCEPTED, pickup OPEN"]
  res --> vol{"Volunteer accepts?"}
  vol -- declines --> res
  vol -- accepts --> asg["Pickup ASSIGNED<br/>all three notified"]
  asg --> pu["Picked up"] --> del["Delivered<br/>request COMPLETED"]
  del --> last{"Last accepted request and<br/>nothing left?"}
  last -- yes --> comp["Donation COMPLETED"] --> endB([End])
  last -- no --> avail
  pending -. "recipient cancels" .-> canc["Request CANCELLED"] --> endA
  res -. "recipient cancels" .-> rel["Quantity released,<br/>pickup CANCELLED"] --> avail
  avail -. "expiry time passes (scheduler)" .-> exp["Donation EXPIRED"] --> endC([End])
```

---

## 10. Design pattern class diagrams

All six patterns from the lab handout are implemented in the same shape as the lab examples (see README §5).

### 10.1 Creational — Singleton and Factory (with Strategy)

```mermaid
classDiagram
  class DistanceCalculator {
    <<Singleton>>
    -DistanceCalculator instance$
    -DistanceCalculator()
    +getInstance()$ DistanceCalculator
    +km(lat1, lng1, lat2, lng2) double
  }
  class MatchingStrategy {
    <<interface — Strategy>>
    +name() String
    +weight() double
    +score(donation, context, now) double
  }
  class DistanceMatchStrategy
  class CategoryMatchStrategy
  class ExpiryUrgencyStrategy
  class MatchingStrategyFactory {
    <<Factory>>
    +getStrategy(String type) MatchingStrategy
  }
  class RecommendationService {
    -List~MatchingStrategy~ strategies
    +recommend(...)
  }
  MatchingStrategy <|.. DistanceMatchStrategy
  MatchingStrategy <|.. CategoryMatchStrategy
  MatchingStrategy <|.. ExpiryUrgencyStrategy
  MatchingStrategyFactory ..> MatchingStrategy : creates
  RecommendationService --> MatchingStrategyFactory : uses
  RecommendationService o-- MatchingStrategy
  DistanceMatchStrategy ..> DistanceCalculator : getInstance()
```

### 10.2 Structural — Adapter, Bridge, Proxy

```mermaid
classDiagram
  class UserDirectory {
    <<interface — Target>>
    +displayNames(ids) Map
  }
  class UserDirectoryAdapter {
    <<Adapter>>
    -UserRepository userRepository
    +displayNames(ids) Map
  }
  class UserRepository {
    <<Adaptee>>
    +findAllById(ids) List~User~
  }
  UserDirectory <|.. UserDirectoryAdapter
  UserDirectoryAdapter --> UserRepository
  RequestService ..> UserDirectory : client

  class ExportableReport {
    <<abstract — Abstraction>>
    #ReportFormat format
    +export() String
  }
  class RescuedFoodReport
  class DashboardStatsReport
  class ReportFormat {
    <<interface — Implementor>>
    +render(title, columns, rows) String
  }
  class CsvReportFormat
  class TextReportFormat
  ExportableReport <|-- RescuedFoodReport
  ExportableReport <|-- DashboardStatsReport
  ExportableReport o-- ReportFormat : bridge
  ReportFormat <|.. CsvReportFormat
  ReportFormat <|.. TextReportFormat

  class AllergenCatalog {
    <<interface — Subject>>
    +list() List
  }
  class RealAllergenCatalog {
    <<RealSubject>>
    +RealAllergenCatalog(repository)
  }
  class AllergenCatalogProxy {
    <<Proxy>>
    -RealAllergenCatalog realCatalog
    +list() List
  }
  AllergenCatalog <|.. RealAllergenCatalog
  AllergenCatalog <|.. AllergenCatalogProxy
  AllergenCatalogProxy --> RealAllergenCatalog : creates on first use
  CategoryService ..> AllergenCatalog : client
```

### 10.3 Flyweight, Factory and Observer (notifications)

```mermaid
classDiagram
  class DomainEvent {
    <<sealed interface>>
  }
  class RequestSubmittedEvent
  class RequestDecidedEvent
  class PickupAssignedEvent
  class PickupDeliveredEvent
  class DonationExpiringSoonEvent
  DomainEvent <|.. RequestSubmittedEvent
  DomainEvent <|.. RequestDecidedEvent
  DomainEvent <|.. PickupAssignedEvent
  DomainEvent <|.. PickupDeliveredEvent
  DomainEvent <|.. DonationExpiringSoonEvent

  class NotificationEventListener {
    <<Observer>>
    +on(DomainEvent) «@TransactionalEventListener AFTER_COMMIT»
  }
  class NotificationFactory {
    <<Factory>>
    +create(DomainEvent) List~Notification~
  }
  class NotificationTemplateFactory {
    <<Flyweight factory>>
    -Map~String, NotificationTemplate~ templates$
    +getTemplate(key)$ NotificationTemplate
  }
  class NotificationTemplate {
    <<Flyweight>>
    -NotificationType type
    -String pattern
    -String refType
    +create(userId, refId, values) Notification
  }
  RequestService ..> DomainEvent : publishes
  PickupService ..> DomainEvent : publishes
  ExpiryService ..> DomainEvent : publishes
  NotificationEventListener ..> DomainEvent : observes
  NotificationEventListener --> NotificationFactory
  NotificationFactory --> NotificationTemplateFactory
  NotificationTemplateFactory o-- NotificationTemplate : shared instances
```

---

## 11. CI/CD pipeline and Git workflow

### 11.1 Pipeline (`.github/workflows/ci.yml`)

```mermaid
flowchart LR
  pr["Push / PR<br/>to develop or main"] --> bt["Build and test<br/>mvn -B verify (34 unit + 17 integration)<br/>npm ci && npm run build<br/>docker build"]
  bt -- red --> block["Merge blocked<br/>(required status check)"]
  bt -- "green, PR" --> review["1 approving review<br/>→ merge"]
  bt -- "green, push to main" --> dr["Deploy to Render<br/>deploy hook + wait for /actuator/health UP"]
  bt -- "green, push to main" --> gh["Publish image to GHCR<br/>:latest and :commit"] --> az["Azure Container App<br/>new revision pulls :latest"]
```

### 11.2 Branching (rounds of feature pull requests)

```mermaid
gitGraph
  commit id: "Initial commit"
  branch develop
  checkout develop
  branch feature/platform-core
  commit id: "M1: build, schema, security"
  checkout develop
  merge feature/platform-core id: "PR #1"
  branch feature/admin-reports
  commit id: "M1: admin, Bridge"
  checkout develop
  branch feature/donation-core
  commit id: "M2: donations, patterns"
  checkout develop
  merge feature/admin-reports id: "PR #2"
  merge feature/donation-core id: "PR #4"
  branch feature/donation-ui
  commit id: "M2: donation pages"
  checkout develop
  branch feature/request-pickup-notification
  commit id: "M3: requests, pickups"
  commit id: "CI demo: red"
  commit id: "fix: green"
  checkout develop
  merge feature/donation-ui id: "PR #5"
  merge feature/request-pickup-notification id: "PR #6"
  branch feature/monitoring-docs
  commit id: "M1: monitoring, docs"
  checkout develop
  branch feature/distribution-ui
  commit id: "M3: pages, seed"
  checkout develop
  merge feature/distribution-ui id: "PR #8"
  merge feature/monitoring-docs id: "PR #7"
  checkout main
  merge develop id: "Release v1.0 (PR #9)" tag: "v1.0.0"
  checkout develop
  branch feature/azure-deployment
  commit id: "ci: GHCR + Azure docs"
  checkout develop
  merge feature/azure-deployment id: "PR #10"
  checkout main
  merge develop id: "Release v1.1 (PR #11)"
```
