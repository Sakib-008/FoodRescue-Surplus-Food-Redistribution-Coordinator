# FoodRescue — Team Allocation

Three members, one application. Each member owns a vertical slice: their own backend packages, tables, endpoints,
tests and React pages. Nobody edits another member's files; shared contracts are changed only by agreement (PR
template asks for it). Integration happens through `develop` in four rounds (section 6).

## 1. Summary

| | Member 1 — Team Lead | Member 2 | Member 3 |
|---|---|---|---|
| Area | Platform, security, users, admin, DevOps | Donations, categories, allergens, discovery, expiry | Requests, volunteer pickups, notifications |
| Branches (rounds) | `feature/platform-core` (1), `feature/admin-reports` (2), `feature/monitoring-docs` (4) | `feature/donation-core` (2), `feature/donation-ui` (3) | `feature/request-pickup-notification` (3), `feature/distribution-ui` (4) |
| Backend packages | `common`, `security`, `user`, `admin`, `contract/UserDirectory` | `donation`, `discovery`, `expiry`, `contract/DonationInventoryService`, `contract/DonationView`, `contract/event` | `request`, `pickup`, `notification` |
| Controllers | AuthController, AdminController | DonationController, CategoryController | RequestController, PickupController, NotificationController |
| Tables | users (+ creates the shared V1 schema) | food_categories, donations, allergens, donation_allergens | donation_requests, pickup_tasks, notifications |
| Migrations | V1, V10 | V20, V21 | — (uses V1 tables) |
| Unit / integration tests | 11 / 5 | 13 / 4 | 10 / 8 |
| Lab design patterns | **Adapter** (`UserDirectoryAdapter`), **Bridge** (report export) | **Singleton** (`DistanceCalculator`), **Factory** (`MatchingStrategyFactory`), **Proxy** (`AllergenCatalogProxy`) | **Flyweight** (`NotificationTemplateFactory`) |
| Further patterns | Builder, DTO, Repository | State (`DonationStatus`), Strategy (matching), Facade (`DonationInventoryService`) | State (`RequestStatus`, `PickupStatus`), Observer (events → notifications), Factory (`NotificationFactory`) |
| Frontend | app shell, UI kit, `lib/`, login/register/profile, landing, admin dashboard, reports | donor "My donations", donation form, browse, detail, recommendations, admin categories | request form, my requests, incoming requests, pickups, notifications page |
| DevOps / docs | Dockerfile, compose, `.env.example`, CI/CD, Render, monitoring, branch protection, README | — | demo seed data (`db/seed`, `scripts/seed.sh`) |

## 2. Member 1 — Platform, Security, Users & Admin (Team Lead)

* **Responsibilities:** project skeleton and shared configuration, the shared database schema (V1, agreed by all
  three in Phase 1), common response/error format, Spring Security with JWT + BCrypt + logout, URL-level RBAC,
  user profile, admin user management (CRUD, enable/disable, role), dashboard statistics and the rescued-food report,
  Docker/Compose, GitHub Actions, Render, monitoring, branch protection, reviewing and merging PRs.
* **Entities:** `User` (`users`), `Role` enum. Base class `BaseEntity` (id, created_at, updated_at) used by everyone.
* **APIs:** `/api/auth/register|login|logout`, `/api/users/me`, `/api/admin/users/**`, `/api/admin/stats`, `/api/admin/reports/rescued`, `/api/admin/reports/{report}/export?format=csv|txt`.
* **Patterns:** Adapter — `user/adapter/UserDirectoryAdapter` adapts `UserRepository` to the `UserDirectory` contract; Bridge — `admin/report/` (reports × formats).
* **Provides to others:** `ApiResponse`, `ApiException`, `GlobalExceptionHandler`, `BaseEntity`, `CurrentUser.get()` / `CurrentUser.id()`,
  roles in the JWT (`ROLE_DONOR` …) so `@PreAuthorize` works, `UserDirectory` (display-name lookups by user id),
  `AbstractIntegrationTest` (Testcontainers + `register(role)` / `loginAdmin()` helpers), the React UI kit and `api()` client.
* **Depends on:** nothing.

## 3. Member 2 — Food Donations, Categories, Discovery & Expiry

* **Responsibilities:** donation CRUD with ownership checks and status rules, categories CRUD (admin), allergens
  (M:M), browse/search/filter (category, text, quantity, expiry, distance), recommendation ranking with matching
  strategies, the inventory contract that reserves/releases quantity with a row lock, automatic expiry and expiry
  warnings.
* **Entities:** `Donation`, `FoodCategory`, `Allergen`, `DonationStatus` (State). Relationships: Donation M:1
  FoodCategory, FoodCategory 1:M Donation, Donation M:M Allergen.
* **APIs:** `/api/donations/**` (create, update, delete, mine, browse, recommended, detail), `/api/categories/**`, `/api/allergens`.
* **Patterns:** Singleton — `discovery/util/DistanceCalculator`; Factory — `discovery/strategy/MatchingStrategyFactory`; Proxy — `donation/catalog/AllergenCatalogProxy`.
* **Provides to others:** `DonationInventoryService` (`getForRequest`, `getViews`, `reserve`, `release`, `markCompleted`), `DonationView`, the domain event records in `contract/event`, `DonationFixtures`
  for tests, `components/food` (FoodImage, ExpiryChip).
* **Depends on:** Member 1 (security, common classes, UI kit).

## 4. Member 3 — Requests, Volunteer Pickups & Notifications

* **Responsibilities:** recipients request quantities (blocked for expired/unavailable food), donors accept/reject,
  over-allocation prevention via `DonationInventoryService.reserve`, cancellation (releases quantity, cancels
  pickup), request edit/remove; pickup tasks opened on acceptance, volunteer accept/decline/picked-up/delivered,
  pickup history; in-app notifications for every step and for expiry warnings; demo seed data.
* **Entities:** `DonationRequest` + `RequestStatus` (State), `PickupTask` + `PickupStatus` (State), `Notification` + `NotificationType`.
* **APIs:** `/api/donations/{id}/requests`, `/api/requests/**`, `/api/pickups/**`, `/api/notifications/**`.
* **Patterns:** Flyweight — `notification/flyweight/NotificationTemplate` + `NotificationTemplateFactory`, used by `NotificationFactory`.
* **Provides to others:** notifications shown by Member 1's `NotificationBell`; request/pickup counts used by the admin report (SQL only).
* **Depends on:** Member 1 (security, `UserDirectory`) and Member 2 (`DonationInventoryService`, events).

## 5. Integration points

```
Member 1 ── security, ApiResponse/ApiException, BaseEntity, CurrentUser, UI kit ──▶ Member 2 and Member 3
Member 1 ── UserDirectory (display names) ─────────────────────────────────────────▶ Member 3
Member 2 ── DonationInventoryService, DonationView (reserve / release quantity) ─────▶ Member 3
Member 2 ── DonationExpiringSoonEvent ─┐
Member 3 ── Request*/Pickup* events ───┴──▶ Member 3's NotificationEventListener ──▶ notifications
```

| Contract | Owner | Used by | Rule |
|---|---|---|---|
| `V1__shared_schema.sql` | M1 (agreed by all) | all | never edited after merge; changes go into a new `V<n>` migration of the table's owner |
| `ApiResponse` / error codes | M1 | all | every controller returns `ApiResponse<T>`; errors are thrown as `ApiException(status, CODE, message)` |
| JWT + roles | M1 | all | `@PreAuthorize("hasRole('X')")`, current user via `CurrentUser.id()` |
| `UserDirectory` | M1 | M3 | read-only display-name lookups by id |
| `DonationInventoryService` | M2 | M3 | the only way M3 changes donation quantities (locked, transactional) |
| `contract/event/*` | M2 (records), published by M2 and M3 | M3 listener | listener runs `AFTER_COMMIT` |

Cross-module references are stored as ids (`donor_id`, `donation_id` …) with real foreign keys, so no member's
entity imports another member's entity.

## 6. Git workflow in rounds

| Round | Member 1 (Team Lead) | Member 2 | Member 3 |
|---|---|---|---|
| 1 | `feature/platform-core` — build, Docker, schema V1/V10, common, security, users, UserDirectory Adapter, auth tests, UI shell, CI, README | — | — |
| 2 | `feature/admin-reports` — admin API, Bridge report export, admin tests, admin & reports pages | `feature/donation-core` — V20/V21, entities, contract & events, Singleton, Factory, strategies, Proxy, services, controllers, expiry, tests | — |
| 3 | (reviews) | `feature/donation-ui` — food components, donation, browse, recommendations, categories pages | `feature/request-pickup-notification` — requests, pickups, Flyweight, notifications, tests, CI fail→fix demo |
| 4 | `feature/monitoring-docs` — Prometheus, Grafana, team allocation | — | `feature/distribution-ui` — request, pickup, notification pages, demo seed |
| then | release PR `develop` → `main`, Render deployment | | |

* `main` and `develop` are protected: no direct pushes, 1 approving review, CI check **Build and test** must pass,
  branch up to date, rules apply to admins too.
* Every feature branch starts from the latest `develop` and its PR goes into `develop`. PRs of the same round touch
  different files, so they can be open at the same time; the second one to merge clicks **Update branch** first.
* Each round only needs the rounds before it (checked: after every PR the backend imports resolve and the frontend builds).
* Reviews: the Team Lead reviews and merges every PR of Members 2 and 3; Member 2 approves the Team Lead's round-1 and
  round-2 PRs, Member 3 the round-4 PR. Nobody approves their own PR.
* After round 4 the Team Lead opens the release PR `develop → main`; merging it deploys to Render.
* Member 3 performs the CI failure demonstration in round 3 (break → red pipeline → fix → green).

## 7. Files per member

Each member's ZIP contains `MY_FILES/` (only their files, in repository layout) and `OWNED_FILES.txt`. Every file of the project belongs to
exactly one member.
