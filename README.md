# Fraud Decision Engine

Fraud Decision Engine is a local-first Java 21 + Spring Boot backend that simulates a real-time fraud evaluation service used in fintech or transactional risk teams. It receives payment-like transactions, applies antifraud rules, calculates a risk score, returns a final decision, and stores full traceability for audit and debugging purposes.

The project is intentionally built as a single application with zero paid or mandatory cloud dependencies. It is meant to be simple to run locally, professional enough for a portfolio, and structured for future extension.

## Highlights

- Real-time fraud evaluation through `POST /api/v1/fraud/evaluate`
- Clean package separation across controller, service, rules, persistence, audit, and events
- Extensible rule engine where each rule contributes score and reason codes
- Versioned rule configuration stored in the database with weights, flags, and thresholds
- Versioned decision flow configuration stored in the database, allowing customer-type branching without recompiling
- Idempotent transaction handling with replay for duplicate requests using the same `transactionId`
- Flyway-managed schema migrations instead of `hibernate.ddl-auto` schema mutation
- H2 local persistence plus an optional PostgreSQL runtime profile
- Versioned event persistence with `TransactionEvaluatedV1`
- Local outbox table ready for async integration later
- Global JSON error handling for validation, duplicates, not found, and unexpected failures
- Spring Boot Actuator + Micrometer enabled for health, metrics, and latency percentiles
- Correlation ID and trace ID propagation through headers, logs, and error responses
- Structured JSON logs and audit records explaining why each decision was made
- Unit and web tests covering main decision paths

## Repository Assets

- Architecture diagram: [docs/architecture.md](docs/architecture.md)
- Postman collection: [postman/fraud-decision-engine.postman_collection.json](postman/fraud-decision-engine.postman_collection.json)
- Maven wrapper included for zero-setup local execution

## Tech Stack

- Java 21
- Spring Boot 3.5
- Maven + Maven Wrapper
- Spring Web
- Spring Validation
- Spring Data JPA
- Flyway
- H2 Database
- PostgreSQL driver
- Spring Boot Actuator
- JUnit 5 + Mockito

## Architecture

The codebase is organized by responsibility to keep HTTP input, evaluation logic, rules, persistence, and observability clearly separated:

- `controller`: REST API endpoints
- `dto`: request and response contracts
- `application/service`: orchestration and business workflows
- `domain`: core decision models and enums
- `flow`: versioned decision flow definitions, nodes, and execution trace
- `rules`: antifraud rules with isolated scoring logic
- `entity`: JPA persistence models
- `repository`: Spring Data repositories
- `mapper`: mapping between domain, DTOs, and entities
- `audit`: structured audit logging
- `event`: versioned event schema, envelope, and local outbox persistence
- `exception`: global error handling and custom exceptions
- `config`: app configuration and seed data

## Architecture Diagram

```mermaid
flowchart LR
    Client[REST Client / Postman / curl]

    subgraph SpringBootApp[Fraud Decision Engine - Spring Boot]
        Controller[FraudEvaluationController]
        EvalService[FraudEvaluationService]
        FlowEngine[DecisionFlowEngine]
        Rules[Fraud Rules]
        ConfigService[FraudConfigurationService]
        FlowConfigService[DecisionFlowConfigurationService]
        LookupServices[Lookup Services + Local Cache]
        Audit[FraudAuditService]
        Metrics[Micrometer + Actuator]
        EventService[FraudEventService / Outbox]
    end

    subgraph Database[(H2 Local / PostgreSQL Profile)]
        TxTable[(transactions)]
        DecisionTable[(fraud_decisions)]
        EventTable[(fraud_events)]
        KnownDevices[(known_devices)]
        BlacklistedIps[(blacklisted_ips)]
        RuleConfigs[(rule_configurations)]
        Thresholds[(decision_threshold_configurations)]
        FlowConfigs[(decision_flow_configurations)]
        FlywayHistory[(flyway_schema_history)]
    end

    Client --> Controller
    Controller --> EvalService
    EvalService --> ConfigService
    EvalService --> FlowConfigService
    EvalService --> LookupServices
    EvalService --> FlowEngine
    FlowEngine --> Rules
    EvalService --> Audit
    EvalService --> Metrics
    EvalService --> EventService

    ConfigService --> RuleConfigs
    ConfigService --> Thresholds
    FlowConfigService --> FlowConfigs
    LookupServices --> KnownDevices
    LookupServices --> BlacklistedIps
    EvalService --> TxTable
    EvalService --> DecisionTable
    EventService --> EventTable
```

More detail is available in [docs/architecture.md](docs/architecture.md).

## Rule Set

Implemented rules in this first version:

1. `HIGH_AMOUNT`
   - `amount > configured amountThreshold` adds the configured `weight`
2. `NEW_DEVICE`
   - unseen `deviceId` for the same `userId` adds the configured `weight`
3. `FOREIGN_COUNTRY`
   - country different from configured `homeCountry` adds the configured `weight`
4. `RAPID_REPEAT_TRANSACTIONS`
   - if the user already has at least the configured number of transactions in the configured time window, the current one adds the configured `weight`
5. `BLACKLISTED_IP`
   - suspicious IP adds the configured `weight`
6. `MISSING_ATA_DOCUMENTATION`
   - if the flow routes an `ATA` customer through the documentary branch and the configured document flag is missing, it adds the configured `weight`

## Dynamic Decision Flow

The engine now has two layers of decision logic:

- atomic fraud rules, still versioned by `rule_configurations`
- a versioned decision tree, stored in `decision_flow_configurations`

The default flow seeded in the project is:

1. route by `customerType`
2. if `ATA`, evaluate documentary rules first
3. evaluate the shared base fraud rules
4. compute the final decision from score thresholds

This gives the project a more realistic shape for transactional risk systems where not every customer segment follows the same path. New branches can be introduced by changing the active flow definition in the database instead of recompiling Java code, as long as the branch reuses supported node types and existing rules.

## Changing Configuration Locally

You can change behavior without touching Java code by editing seeded rows in the H2 console:

- `rule_configurations`: enable or disable rules, change weights, update rule parameters
- `decision_threshold_configurations`: move `review` and `reject` thresholds
- `decision_flow_configurations`: activate a different flow version or replace the JSON definition of the active flow

The H2 console is available at `http://localhost:8080/h2-console`.

## Database Migrations

The project now manages schema creation through Flyway migrations under `src/main/resources/db/migration`.

- local H2 startup runs Flyway first and then Hibernate validates the mapped schema
- `spring.jpa.hibernate.ddl-auto` is set to `validate`, not `update`
- the baseline schema lives in `V1__baseline_schema.sql`

This keeps local execution simple while moving the project closer to a production-safe database lifecycle.

Decision thresholds:

- `score >= configured rejectThreshold` -> `REJECT`
- `score >= configured reviewThreshold` and `< rejectThreshold` -> `REVIEW`
- `score < configured reviewThreshold` -> `APPROVE`

## Data Model

The application persists full evaluation traceability in:

- `transactions`
- `fraud_decisions`
- `fraud_events`
- `known_devices`
- `blacklisted_ips`
- `rule_configurations`
- `decision_threshold_configurations`
- `decision_flow_configurations`

Seed data is loaded on startup with example blacklisted IPs and known devices.
It also loads a default active rule configuration version with editable weights, thresholds, and enablement flags.

## Running Locally

### From terminal

Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

macOS / Linux:

```bash
./mvnw spring-boot:run
```

The application starts on `http://localhost:8080`.

### PostgreSQL profile

If you want to run against PostgreSQL locally:

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=postgres
```

Environment variables used by the profile:

- `FRAUD_DB_URL`
- `FRAUD_DB_USERNAME`
- `FRAUD_DB_PASSWORD`

### Run tests

Windows:

```powershell
.\mvnw.cmd test
```

macOS / Linux:

```bash
./mvnw test
```

## Main Endpoint

### Evaluate a transaction

`POST /api/v1/fraud/evaluate`

Request:

```json
{
  "transactionId": "tx-1001",
  "userId": "user-55",
  "amount": 250000,
  "currency": "ARS",
  "merchantId": "MERC-01",
  "channel": "WEB",
  "country": "AR",
  "deviceId": "dev-888",
  "ipAddress": "192.168.0.10"
}
```

Response:

```json
{
  "transactionId": "tx-1001",
  "configurationVersion": 1,
  "flowId": "customer-segment-fraud-flow",
  "flowVersion": 1,
  "decision": "REVIEW",
  "riskScore": 50,
  "reasons": [
    "HIGH_AMOUNT",
    "NEW_DEVICE"
  ],
  "evaluatedAt": "2026-04-15T10:22:00",
  "evaluationTimeMs": 14
}
```

Example `curl`:

```bash
curl -X POST http://localhost:8080/api/v1/fraud/evaluate \
  -H "Content-Type: application/json" \
  -d '{
    "transactionId":"tx-1001",
    "userId":"user-55",
    "amount":250000,
    "currency":"ARS",
    "merchantId":"MERC-01",
    "channel":"WEB",
    "country":"AR",
    "deviceId":"dev-888",
    "ipAddress":"192.168.0.10"
  }'
```

Optional routing fields for advanced scenarios:

- `customerType`: defaults to `STANDARD`
- `documentFlags`: optional map such as `{ "ATA_DOCUMENTATION": true }`

Example `ATA` request:

```json
{
  "transactionId": "tx-ata-1001",
  "userId": "user-ata",
  "amount": 1500,
  "currency": "ARS",
  "merchantId": "MERC-01",
  "channel": "WEB",
  "country": "AR",
  "deviceId": "dev-ata",
  "ipAddress": "192.168.0.25",
  "customerType": "ATA",
  "documentFlags": {
    "ATA_DOCUMENTATION": false
  }
}
```

## curl Examples

Get a stored decision by `transactionId`:

```bash
curl http://localhost:8080/api/v1/fraud/decisions/tx-1001
```

List recent decisions:

```bash
curl "http://localhost:8080/api/v1/fraud/decisions?page=0&size=20"
```

Inspect pending outbox events:

```bash
curl "http://localhost:8080/api/v1/fraud/events?status=PENDING&page=0&size=20"
```

Inspect one outbox event:

```bash
curl http://localhost:8080/api/v1/fraud/events/<eventId>
```

Check health:

```bash
curl http://localhost:8080/actuator/health
```

Inspect evaluation latency metrics:

```bash
curl http://localhost:8080/actuator/metrics/fraud.evaluation.duration
```

## Additional Endpoints

- `GET /api/v1/fraud/decisions/{transactionId}`: fetch one decision by transaction id
- `GET /api/v1/fraud/decisions?page=0&size=20`: list decisions with pagination
- `GET /api/v1/fraud/events/{eventId}`: fetch one persisted outbox event
- `GET /api/v1/fraud/events?status=PENDING&page=0&size=20`: inspect outbox events by status
- `GET /actuator/health`: application health
- `GET /actuator/metrics`: available metrics
- `GET /actuator/caches`: active local caches
- `GET /h2-console`: local H2 console

## Observability and Traceability

Each evaluation produces:

- an audit log entry with the received request
- the active configuration version used for the decision
- the full rule evaluation trace, including enabled flag, weight, match result, and contributed score
- the calculated score and final decision
- evaluation duration in milliseconds
- a stored versioned outbox event with payload `TransactionEvaluatedV1`
- propagated `X-Correlation-Id` and `X-Trace-Id` headers

Logs are emitted as structured JSON using Spring Boot native structured logging support.
The same correlation and trace ids are also returned in API error responses to make debugging easier.

Basic custom metrics are also recorded:

- `fraud.evaluation.duration`
- `fraud.evaluation.phase.duration{phase=lookup|rules|persistence}`
- `fraud.evaluation.total{decision=...}`
- `fraud.evaluation.replay.total{decision=...}`
- `fraud.rule.evaluations.total{rule=..., enabled=..., matched=...}`
- `fraud.rule.triggered.total{rule=...}`
- `fraud.rule.duration{rule=...}`
- `fraud.flow.execution.total{flowId=..., flowVersion=..., decision=...}`
- `fraud.flow.node.executions.total{flowId=..., nodeId=..., nodeType=..., outcome=...}`

Latency percentiles are available for `fraud.evaluation.duration` through Actuator / Micrometer:

- p50
- p95
- p99

Useful local endpoints:

- `GET /actuator/health`
- `GET /actuator/metrics`
- `GET /actuator/metrics/fraud.evaluation.duration`
- `GET /actuator/metrics/fraud.rule.duration`
- `GET /actuator/metrics/fraud.evaluation.phase.duration`
- `GET /actuator/caches`

## Performance

Performance instrumentation is built into the evaluation flow:

- total evaluation time is stored in `evaluationTimeMs`
- per-rule execution time is captured in `ruleEvaluations[*].executionTimeMicros`
- per-rule latency metrics are exposed through `fraud.rule.duration`
- per-phase latency metrics are exposed through `fraud.evaluation.phase.duration`
- slow rules and slow evaluations emit structured warning logs
- hot read paths use local in-memory caching for:
  - active fraud configuration
  - blacklisted IP lookups
  - known device existence checks

### Manual benchmark

A lightweight benchmark test is included for local baselining:

```powershell
.\mvnw.cmd "-Dfraud.benchmark.enabled=true" "-Dfraud.benchmark.iterations=500" "-Dfraud.benchmark.warmup=100" "-Dtest=FraudEvaluationBenchmarkTest" test
```

Sample baseline measured in this environment for the hot service path with mocked persistence:

- average: `485 micros`
- p50: `438 micros`
- p95: `745 micros`
- p99: `985 micros`

This benchmark is intentionally simple and should be treated as a code-path baseline, not an end-to-end SLA.

### Expected Latency

Expected local end-to-end latency after warm-up on a typical developer laptop:

- hot path with cache hits and no heavy rule matches: usually low single-digit milliseconds
- transactions that require multiple repository reads and synchronous persistence: usually single-digit to low double-digit milliseconds
- cold start, first-hit cache misses, or local resource contention: can be noticeably higher

### Current Bottlenecks

The main latency drivers in the current monolith are:

- cold-cache configuration and lookup reads on the first requests
- synchronous writes for `transactions`, `fraud_decisions`, and `fraud_events`
- H2 + JPA overhead, which is convenient locally but not representative of a tuned production database

### Optimizations Already Applied

- removed a redundant `known_device` existence lookup during the same evaluation
- added local caching for high-frequency lookups
- added per-rule timing so slow rules can be identified quickly
- added per-phase timing to separate lookup, rule execution, and persistence costs
- replaced the rapid repeat derived JPA count with a raw SQL query capped by threshold and ordered for composite-index use
- kept the transactional outbox local and simple while preparing it for future async publication

### Optimization Ideas

- replace the default cache manager with Caffeine if cache pressure grows
- move outbox publication fully async while keeping the transactional write local
- validate the rapid repeat query with `EXPLAIN ANALYZE` against PostgreSQL and revisit indexing with real data volume
- consider pre-aggregated velocity counters if the repeat-transaction rule becomes dominant
- batch or defer non-critical persistence work if end-to-end latency becomes the main goal

## Event Schema and Outbox

Fraud events are stored in `fraud_events` as a simple transactional outbox. The row stores queryable metadata such as:

- `eventId`
- `aggregateType`
- `aggregateId`
- `eventType`
- `eventVersion`
- `publicationStatus`
- `publishAttempts`
- `occurredAt`
- `publishedAt`
- `createdAt`

Every persisted event also uses a consistent JSON envelope:

```json
{
  "metadata": {
    "eventId": "7d3d0c27-3167-4c35-8f2e-1a13cb0b7d5d",
    "eventType": "TransactionEvaluatedV1",
    "eventVersion": 1,
    "aggregateType": "TRANSACTION",
    "aggregateId": "tx-1001",
    "occurredAt": "2026-04-15T10:22:00",
    "correlationId": "corr-123",
    "traceId": "trace-456"
  },
  "payload": {
    "transactionId": "tx-1001",
    "userId": "user-55",
    "configurationVersion": 1,
    "flowId": "customer-segment-fraud-flow",
    "flowVersion": 1,
    "reviewThreshold": 40,
    "rejectThreshold": 70,
    "riskScore": 72,
    "decision": "REJECT",
    "reasons": ["HIGH_AMOUNT", "NEW_DEVICE"],
    "ruleEvaluations": [],
    "decisionFlowTrace": {
      "flowId": "customer-segment-fraud-flow",
      "flowVersion": 1,
      "steps": []
    },
    "evaluatedAt": "2026-04-15T10:22:00",
    "evaluationTimeMs": 14
  }
}
```

Current outbox statuses:

- `PENDING`: event is ready to be published by a future async integration
- `PUBLISHED`: event was successfully delivered by an external publisher
- `FAILED`: a publish attempt failed and can be retried later

Event query endpoints:

- `GET /api/v1/fraud/events/{eventId}`
- `GET /api/v1/fraud/events?status=PENDING&page=0&size=20`

## Idempotency and Concurrency

- The engine computes a deterministic fingerprint for each normalized transaction request.
- If the same `transactionId` arrives again with the same payload, the API returns the previously stored decision instead of processing it again.
- If the same `transactionId` arrives with a different payload, the API returns `409 Conflict`.
- Within this single-node local application, requests for the same `transactionId` are serialized with an in-memory lock so concurrent duplicates do not execute the evaluation flow twice.

## Design Notes

- The service layer orchestrates evaluation, persistence, audit, and event creation, while the rules remain isolated and easy to extend.
- Rules are controlled by versioned database configuration, so thresholds, weights, and enablement can change without editing Java code.
- The flow layer is controlled by a versioned JSON definition stored in the database, so customer routing can evolve without recompiling the application.
- DTOs are separated from entities to keep the HTTP contract independent from persistence.
- H2 remains the zero-friction local runtime, but the schema is now versioned through Flyway and a PostgreSQL profile is available.
- Events are stored in the database as a simple outbox instead of using Kafka or RabbitMQ to keep the first version intentionally simple.
- The event envelope is stable and versioned so a publisher can later push the exact same payload to Kafka, RabbitMQ, webhooks, or another async transport.

## Tradeoffs

- Monolith over microservices:
  chosen to keep local setup simple, reduce infrastructure noise, and focus the portfolio value on backend design rather than platform complexity.
- H2 over PostgreSQL:
  chosen as the default local runtime for zero-friction execution, while PostgreSQL is exposed as an optional profile for more realistic validation.
- Flyway over `ddl-auto`:
  chosen so schema evolution is explicit, reviewable, and safe to promote across environments.
- Database outbox over message broker:
  chosen to preserve event traceability and future async-readiness without introducing Kafka or RabbitMQ in the first version.
- In-memory locking over distributed idempotency coordination:
  good enough for a single-node local app, but not sufficient for a horizontally scaled production deployment.
- Local caches over external cache infrastructure:
  improves hot-path lookups without adding Redis or another dependency, but cache invalidation remains intentionally simple in this version.

## Future Improvements

- Merchant-level risk signals and velocity checks
- Rule configuration from database or YAML
- Admin endpoints to inspect and switch active flow versions safely
- Decision overrides and manual review workflow
- Idempotency keys and stronger concurrency handling
- OpenAPI documentation
- Liquibase alternative or more granular migration strategy if the schema lifecycle becomes more complex
- Container packaging with Docker Compose if needed
- OpenTelemetry tracing export for external observability backends

## What I'd Do Next In Production

- Run the service on PostgreSQL by default, keep Flyway migrations as the schema contract, and validate the rapid repeat query plan with production-like data volume.
- Move outbox publication to a background publisher and wire it to Kafka, SNS/SQS, or another event transport while keeping the transactional write local.
- Add stronger idempotency guarantees for multi-instance deployments, likely backed by the database or Redis rather than in-memory locks.
- Introduce authentication, authorization, and rate limiting around public endpoints.
- Add OpenAPI documentation, dashboards, and alerting for latency, error rate, replay rate, and slow-rule detection.
- Expand the fraud model with merchant risk, user velocity, geographic consistency, historical behavior, and manual review workflows.
- Add performance and load testing against a production-like database profile with realistic seed volume.
