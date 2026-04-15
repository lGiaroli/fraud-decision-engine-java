# Architecture Notes

This document summarizes the major moving parts of the Fraud Decision Engine and how they interact during a transaction evaluation.

## System View

```mermaid
flowchart LR
    User[Browser / Postman / curl]

    subgraph UI[Local Demo Surface]
        Dashboard[Static SaaS Dashboard]
        ApiInfo[GET /api/v1/info]
    end

    subgraph App[Spring Boot Application]
        EvalController[FraudEvaluationController]
        ConfigController[FraudConfigurationController]
        AdminController[FraudAdministrationController]
        ReviewController[ManualReviewController]
        UiController[UiController]
        EvalService[FraudEvaluationService]
        AdminService[FraudAdministrationService]
        ReviewService[ManualReviewService]
        FlowEngine[DecisionFlowEngine]
        RuleExec[RuleExecutionService]
        MetricsService[FraudMetricsService]
        AuditService[FraudAuditService]
        EventService[FraudEventService]
        QueryServices[Decision / Event / Config Query Services]
        LockManager[TransactionExecutionLockManager]
        Cache[Local Cache]
    end

    subgraph DB[(H2 Local / PostgreSQL Profile)]
        Tx[(transactions)]
        Decisions[(fraud_decisions)]
        Events[(fraud_events)]
        Known[(known_devices)]
        Blacklist[(blacklisted_ips)]
        RuleConfig[(rule_configurations)]
        ThresholdConfig[(decision_threshold_configurations)]
        FlowConfig[(decision_flow_configurations)]
        ReviewActions[(manual_review_actions)]
        ConfigAudit[(configuration_change_audit)]
        Flyway[(flyway_schema_history)]
    end

    User --> Dashboard
    User --> ApiInfo
    User --> EvalController
    User --> ConfigController
    User --> AdminController
    User --> ReviewController
    Dashboard --> EvalController
    Dashboard --> ConfigController
    Dashboard --> AdminController
    Dashboard --> ReviewController
    Dashboard --> QueryServices
    Dashboard --> ApiInfo

    EvalController --> LockManager
    LockManager --> EvalService
    AdminController --> AdminService
    ReviewController --> ReviewService
    EvalService --> Cache
    EvalService --> FlowEngine
    FlowEngine --> RuleExec
    EvalService --> MetricsService
    EvalService --> AuditService
    EvalService --> EventService
    EvalService --> Tx
    EvalService --> Decisions
    EventService --> Events

    QueryServices --> Decisions
    QueryServices --> Events
    QueryServices --> RuleConfig
    QueryServices --> ThresholdConfig
    QueryServices --> FlowConfig
    AdminService --> RuleConfig
    AdminService --> ThresholdConfig
    AdminService --> FlowConfig
    AdminService --> ConfigAudit
    ReviewService --> Decisions
    ReviewService --> ReviewActions

    Cache --> Known
    Cache --> Blacklist
```

## Request Lifecycle

The main flow for `POST /api/v1/fraud/evaluate` is:

1. the controller validates the incoming DTO
2. a correlation id / trace id context is established
3. the request is normalized and fingerprinted
4. the single-node lock manager serializes concurrent requests for the same `transactionId`
5. the service checks whether the request should be replayed or rejected as a conflict
6. active rule configuration, thresholds, and flow definition are loaded
7. supporting lookups are resolved, using local cache where appropriate
8. the decision flow engine traverses the active node graph
9. each configured rule contributes match state, score, and timing
10. the final score is converted into `APPROVE`, `REVIEW`, or `REJECT`
11. transaction, decision, audit, and outbox event records are persisted
12. Micrometer metrics and structured logs are emitted

## Configuration Model

Runtime behavior is controlled by data, not only by code.

### Rule configuration

`rule_configurations` stores:

- reason code
- enabled flag
- rule weight
- rule parameters
- configuration version

### Threshold configuration

`decision_threshold_configurations` stores:

- review threshold
- reject threshold
- configuration version

### Decision flow configuration

`decision_flow_configurations` stores:

- flow id
- flow version
- active flag
- JSON definition for the node graph

This allows the application to evolve from a flat rule list into a branching flow without recompiling every time the routing changes.

## Persistence Model

The main persisted artifacts are:

- `transactions`
  the original normalized request plus metadata needed for replay and concurrency control
- `fraud_decisions`
  the engine decision, final decision, and manual review status
- `fraud_events`
  the transactional outbox row plus versioned event payload
- `known_devices`
  user/device history used by `NEW_DEVICE`
- `blacklisted_ips`
  suspicious IP reference data
- `manual_review_actions`
  analyst approvals, rejects, overrides, and notes
- `configuration_change_audit`
  version save and activation history for thresholds, rules, and flows

## Outbox Pattern

The current implementation intentionally avoids Kafka or RabbitMQ while still preparing for asynchronous integration later.

Each evaluation writes a stable versioned event:

- `eventType = TransactionEvaluatedV1`
- `eventVersion = 1`
- `publicationStatus = PENDING | PUBLISHED | FAILED`

That keeps the event contract stable and queryable while making a future publisher straightforward to add.

## Observability Model

The project exposes several layers of observability:

- structured ECS-style logs
- correlation id and trace id propagation
- Actuator health, metrics, caches, and loggers endpoints
- Micrometer timers and counters
- per-evaluation latency
- per-phase latency
- per-rule latency
- per-decision counters
- per-flow-node counters

The built-in dashboard consumes those operational views to make the repo easier to understand during a live demo.

## Configuration Admin and Manual Review

Two operational workflows now sit directly in the product surface:

- configuration admin
  users can edit thresholds, rule weights, rule flags, and the active flow JSON from the dashboard, save a new version, activate it, and inspect the resulting audit entries
- manual review
  `REVIEW` decisions enter a queue where an analyst can approve, reject, or override the final decision while attaching notes that remain queryable in persistence

This keeps the project portfolio-friendly because it demonstrates not just scoring logic, but also the adjacent tooling that real risk teams rely on every day.

## Performance Notes

Performance-sensitive choices already present:

- Flyway-managed schema instead of `ddl-auto` mutation
- local caching for active config and hot lookup paths
- explicit timing at evaluation, phase, and rule level
- optimized SQL path for rapid repeat checks
- local monolith-friendly outbox instead of immediate async infrastructure

The current single-node design is intentionally pragmatic for local use while still exposing the exact seams that would matter in production.
