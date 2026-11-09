# Changelog

All notable changes to FoodDash are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses [semantic versioning](https://semver.org/).

## [Unreleased]

### Added
- Contribution rules, pull-request template, bug-report form and security policy.
- CI on every pull request (title check, secret scan, build) and weekly Dependabot updates.
- Google Java Style, checked by Spotless in every build.
- MySQL schema and demo data through Flyway migrations.
- One RFC 9457 Problem Details error shape for the whole API; OpenAPI documentation at `/swagger-ui.html`.
- List restaurants a page at a time with a cursor (`GET /api/v1/restaurants`), and a home page.
- A restaurant's menu (`GET /api/v1/restaurants/{id}/menu`), and a menu page.
- Place and pay for an order with an `Idempotency-Key` (`POST /api/v1/orders`); read your own order (`GET /api/v1/orders/{id}`).
- Cancellation rules in the order service: before pickup only, refunding paid orders.
- Riders accept orders (`POST /api/v1/orders/{id}/assignment`); a second rider gets 409.
- Cancel an order before pickup (`POST /api/v1/orders/{id}/cancel`).
- Restaurant order history for staff, newest first (`GET /api/v1/restaurants/{id}/orders`).
- A `sql` profile that logs every SQL statement the app sends.
- A lab database for SQL practice (`db/lab/`): 300,004 orders from January to October.
- Delivery fees by road distance: 30 taka up to 3 km, 45 up to 6 km, 60 up to 10 km, free when the items cost 500 taka or more; no delivery beyond 10 km or outside the areas served (422).
- Discount codes (`discountCode` when placing an order): a percentage off the items total, rounded down to whole taka and capped, from a minimum order; the order keeps its discount (migration V4).
- A rider carries at most three active orders; accepting a fourth gets 409.
- A checkout page: order from a restaurant's menu page; the confirmation page (`/orders/{id}`) shows the items, discount, delivery fee and total.
- End-to-end tests of the checkout page in a real browser (Playwright for Java, `./mvnw verify -Pe2e`), with a trace for each test.
- A Postman collection of the API with test scripts, and a local environment (`postman/`), runnable with Newman.

### Changed
- Restaurant order history uses an index on restaurant and time (migration V3): 20 index rows read instead of 60,002 orders sorted.
- Restaurant order history loads each order's customer in the same query: two queries for 20 orders instead of 22.
- The flat 40-taka delivery fee is replaced by the distance fees.
- Money comparisons in the pricing rules use named helpers (`Money.isAtLeast`, `Money.isMoreThan`) instead of `compareTo`.
- Pricing (distance, delivery fee, discount) moves out of `OrderService` into `OrderPricing`.
- The API tests run against a real MySQL 8.4 in Testcontainers instead of H2, as integration tests (`*IT`, in `verify`); `./mvnw test` runs only the unit tests. `./mvnw spring-boot:test-run` starts a throwaway MySQL too. H2 is gone.
- CI's build job also runs the integration tests, the end-to-end tests in Chromium and the Postman collection (Newman) against FoodDash on a MySQL service container.

### Fixed
- Two riders accepting the same order at the same moment: the order row is now locked while a rider accepts it, so the second rider gets 409.
- Items costing exactly 500 taka paid for delivery, and items costing exactly a code's minimum were refused the code: `Money.isAtLeast` left out the threshold itself.
