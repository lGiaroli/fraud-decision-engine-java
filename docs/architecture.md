# Architecture Diagram

```mermaid
flowchart LR
    Client[REST Client / Postman / curl]

    subgraph SpringBootApp[Fraud Decision Engine - Spring Boot]
        Controller[FraudEvaluationController]
        EvalService[FraudEvaluationService]
        Rules[Fraud Rules]
        ConfigService[FraudConfigurationService]
        LookupServices[Lookup Services + Local Cache]
        Audit[FraudAuditService]
        Metrics[Micrometer + Actuator]
        EventService[FraudEventService / Outbox]
    end

    subgraph H2[(H2 Database)]
        TxTable[(transactions)]
        DecisionTable[(fraud_decisions)]
        EventTable[(fraud_events)]
        KnownDevices[(known_devices)]
        BlacklistedIps[(blacklisted_ips)]
        RuleConfigs[(rule_configurations)]
        Thresholds[(decision_threshold_configurations)]
    end

    Client --> Controller
    Controller --> EvalService
    EvalService --> ConfigService
    EvalService --> LookupServices
    EvalService --> Rules
    EvalService --> Audit
    EvalService --> Metrics
    EvalService --> EventService

    ConfigService --> RuleConfigs
    ConfigService --> Thresholds
    LookupServices --> KnownDevices
    LookupServices --> BlacklistedIps
    EvalService --> TxTable
    EvalService --> DecisionTable
    EventService --> EventTable
```

## Notes

- HTTP input is isolated in the controller layer.
- The evaluation service orchestrates the full decision flow but keeps rule logic delegated to dedicated rule classes.
- High-frequency reads such as active configuration, known device lookups, and blacklisted IP lookups use local in-memory caching.
- All evaluations persist traceability, decision output, and a versioned outbox event for future asynchronous publication.
- Actuator and Micrometer expose operational signals such as end-to-end latency, phase latency, and per-rule timing.
