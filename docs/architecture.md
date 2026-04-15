# Architecture Diagram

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

## Notes

- HTTP input is isolated in the controller layer.
- The evaluation service orchestrates the full decision flow but keeps flow traversal and rule logic delegated to dedicated components.
- Decision routing is now driven by a versioned JSON flow definition stored in `decision_flow_configurations`.
- Schema lifecycle is managed by Flyway migrations, while Hibernate runs in validation mode.
- High-frequency reads such as active configuration, known device lookups, and blacklisted IP lookups use local in-memory caching.
- The rapid repeat rule now uses a native SQL query capped by threshold to keep the hot path closer to index-friendly database access.
- All evaluations persist traceability, decision output, and a versioned outbox event for future asynchronous publication.
- Actuator and Micrometer expose operational signals such as end-to-end latency, phase latency, per-rule timing, and per-flow node execution counts.
