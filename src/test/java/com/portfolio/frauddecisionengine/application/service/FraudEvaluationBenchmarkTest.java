package com.portfolio.frauddecisionengine.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.portfolio.frauddecisionengine.audit.FraudAuditService;
import com.portfolio.frauddecisionengine.config.PerformanceProperties;
import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.domain.DecisionThresholdConfiguration;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.dto.FraudEvaluationRequest;
import com.portfolio.frauddecisionengine.entity.FraudDecisionEntity;
import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import com.portfolio.frauddecisionengine.entity.TransactionEntity;
import com.portfolio.frauddecisionengine.event.EventAggregateType;
import com.portfolio.frauddecisionengine.event.EventPublicationStatus;
import com.portfolio.frauddecisionengine.event.FraudEventService;
import com.portfolio.frauddecisionengine.flow.ActiveDecisionFlow;
import com.portfolio.frauddecisionengine.flow.DecisionFlowConditionDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowConditionType;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeDefinition;
import com.portfolio.frauddecisionengine.flow.DecisionFlowNodeType;
import com.portfolio.frauddecisionengine.flow.FlowDecisionStrategy;
import com.portfolio.frauddecisionengine.mapper.FraudDecisionMapper;
import com.portfolio.frauddecisionengine.mapper.TransactionMapper;
import com.portfolio.frauddecisionengine.repository.BlacklistedIpRepository;
import com.portfolio.frauddecisionengine.repository.FraudDecisionRepository;
import com.portfolio.frauddecisionengine.repository.KnownDeviceRepository;
import com.portfolio.frauddecisionengine.repository.TransactionRepository;
import com.portfolio.frauddecisionengine.repository.TransactionVelocityQueryRepository;
import com.portfolio.frauddecisionengine.rules.BlacklistedIpRule;
import com.portfolio.frauddecisionengine.rules.ForeignCountryRule;
import com.portfolio.frauddecisionengine.rules.FraudRule;
import com.portfolio.frauddecisionengine.rules.HighAmountRule;
import com.portfolio.frauddecisionengine.rules.MissingAtaDocumentationRule;
import com.portfolio.frauddecisionengine.rules.NewDeviceRule;
import com.portfolio.frauddecisionengine.rules.RapidRepeatTransactionsRule;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@EnabledIfSystemProperty(named = "fraud.benchmark.enabled", matches = "true")
class FraudEvaluationBenchmarkTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private FraudDecisionRepository fraudDecisionRepository;

    @Mock
    private TransactionVelocityQueryRepository transactionVelocityQueryRepository;

    @Mock
    private KnownDeviceRepository knownDeviceRepository;

    @Mock
    private BlacklistedIpRepository blacklistedIpRepository;

    @Mock
    private FraudEventService fraudEventService;

    @Mock
    private FraudAuditService fraudAuditService;

    @Mock
    private FraudConfigurationService fraudConfigurationService;

    @Mock
    private DecisionFlowConfigurationService decisionFlowConfigurationService;

    @Test
    void shouldPrintSimplePerformanceBaseline() {
        int warmupIterations = Integer.getInteger("fraud.benchmark.warmup", 100);
        int measuredIterations = Integer.getInteger("fraud.benchmark.iterations", 500);

        List<FraudRule> rules = List.of(
                new HighAmountRule(),
                new NewDeviceRule(),
                new ForeignCountryRule(),
                new RapidRepeatTransactionsRule(),
                new BlacklistedIpRule(),
                new MissingAtaDocumentationRule()
        );

        Clock clock = Clock.fixed(Instant.parse("2026-04-15T10:22:00Z"), ZoneOffset.UTC);
        PerformanceProperties performanceProperties = new PerformanceProperties();
        RuleExecutionService ruleExecutionService = new RuleExecutionService(
                rules,
                fraudAuditService,
                performanceProperties
        );
        FraudEvaluationService service = new FraudEvaluationService(
                transactionRepository,
                fraudDecisionRepository,
                transactionVelocityQueryRepository,
                new KnownDeviceLookupService(knownDeviceRepository),
                new BlacklistedIpLookupService(blacklistedIpRepository),
                new TransactionMapper(),
                new FraudDecisionMapper(),
                fraudEventService,
                fraudAuditService,
                fraudConfigurationService,
                decisionFlowConfigurationService,
                new DecisionFlowEngine(ruleExecutionService),
                new FraudMetricsService(new SimpleMeterRegistry()),
                performanceProperties,
                new TransactionExecutionLockManager(),
                new TransactionFingerprintService(),
                clock
        );

        lenient().when(transactionRepository.save(any(TransactionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(fraudDecisionRepository.save(any(FraudDecisionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(fraudEventService.storeTransactionEvaluated(any(FraudAssessment.class), any()))
                .thenReturn(new FraudEventEntity(
                        1L,
                        "evt-benchmark",
                        EventAggregateType.TRANSACTION,
                        "tx-benchmark",
                        "TransactionEvaluatedV1",
                        1,
                        EventPublicationStatus.PENDING,
                        "{}",
                        0,
                        null,
                        LocalDateTime.of(2026, 4, 15, 10, 22),
                        null,
                        LocalDateTime.of(2026, 4, 15, 10, 22)
                ));

        when(transactionRepository.findByTransactionId(any())).thenReturn(java.util.Optional.empty());
        when(fraudConfigurationService.getActiveConfiguration()).thenReturn(defaultConfiguration());
        when(decisionFlowConfigurationService.getActiveFlow()).thenReturn(defaultDecisionFlow());
        when(knownDeviceRepository.existsByUserIdAndDeviceId(any(), any())).thenReturn(true);
        when(blacklistedIpRepository.existsByIpAddress(any())).thenReturn(false);
        when(transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(any(), any(), anyInt())).thenReturn(0L);

        for (int i = 0; i < warmupIterations; i++) {
            service.evaluate(request(i, "warmup"));
        }

        List<Long> samplesMicros = new ArrayList<>();
        for (int i = 0; i < measuredIterations; i++) {
            long startedAt = System.nanoTime();
            service.evaluate(request(i, "bench"));
            samplesMicros.add((System.nanoTime() - startedAt) / 1_000);
        }

        samplesMicros.sort(Comparator.naturalOrder());
        long avgMicros = Math.round(samplesMicros.stream().mapToLong(Long::longValue).average().orElse(0));
        long p50Micros = percentile(samplesMicros, 0.50);
        long p95Micros = percentile(samplesMicros, 0.95);
        long p99Micros = percentile(samplesMicros, 0.99);

        System.out.printf(
                "%nFraudEvaluationBenchmark avg=%d micros p50=%d micros p95=%d micros p99=%d micros iterations=%d%n",
                avgMicros,
                p50Micros,
                p95Micros,
                p99Micros,
                measuredIterations
        );

        assertThat(samplesMicros).hasSize(measuredIterations);
    }

    private long percentile(List<Long> samplesMicros, double percentile) {
        if (samplesMicros.isEmpty()) {
            return 0L;
        }
        int index = (int) Math.ceil(percentile * samplesMicros.size()) - 1;
        int safeIndex = Math.max(0, Math.min(index, samplesMicros.size() - 1));
        return samplesMicros.get(safeIndex);
    }

    private FraudEvaluationRequest request(int sequence, String prefix) {
        return new FraudEvaluationRequest(
                prefix + "-tx-" + sequence,
                "user-benchmark",
                new BigDecimal("1500"),
                "ARS",
                "MERC-01",
                "WEB",
                "AR",
                "dev-known",
                "192.168.0.10",
                null,
                java.util.Map.of()
        );
    }

    private ActiveFraudConfiguration defaultConfiguration() {
        int version = 1;
        return new ActiveFraudConfiguration(
                version,
                new DecisionThresholdConfiguration(version, 40, 70),
                List.of(
                        new RuleConfiguration(ReasonCode.HIGH_AMOUNT, version, true, 30, java.util.Map.of("amountThreshold", "100000")),
                        new RuleConfiguration(ReasonCode.NEW_DEVICE, version, true, 20, java.util.Map.of()),
                        new RuleConfiguration(ReasonCode.FOREIGN_COUNTRY, version, true, 25, java.util.Map.of("homeCountry", "AR")),
                        new RuleConfiguration(ReasonCode.RAPID_REPEAT_TRANSACTIONS, version, true, 30, java.util.Map.of(
                                "transactionCountThreshold", "3",
                                "lookbackMinutes", "5"
                        )),
                        new RuleConfiguration(ReasonCode.BLACKLISTED_IP, version, true, 40, java.util.Map.of()),
                        new RuleConfiguration(ReasonCode.MISSING_ATA_DOCUMENTATION, version, true, 45, java.util.Map.of(
                                "documentFlag", "ATA_DOCUMENTATION"
                        ))
                ).stream().collect(java.util.stream.Collectors.toMap(RuleConfiguration::reasonCode, configuration -> configuration))
        );
    }

    private ActiveDecisionFlow defaultDecisionFlow() {
        return new ActiveDecisionFlow(
                "customer-segment-fraud-flow",
                1,
                "customer-segment-router",
                List.of(
                        new DecisionFlowNodeDefinition(
                                "customer-segment-router",
                                DecisionFlowNodeType.BRANCH,
                                new DecisionFlowConditionDefinition(
                                        DecisionFlowConditionType.CUSTOMER_TYPE_EQUALS,
                                        "customerType",
                                        "ATA"
                                ),
                                "ata-document-rules",
                                "base-risk-rules",
                                List.of(),
                                null,
                                null
                        ),
                        new DecisionFlowNodeDefinition(
                                "ata-document-rules",
                                DecisionFlowNodeType.RULE_SET,
                                null,
                                null,
                                null,
                                List.of(ReasonCode.MISSING_ATA_DOCUMENTATION),
                                "base-risk-rules",
                                null
                        ),
                        new DecisionFlowNodeDefinition(
                                "base-risk-rules",
                                DecisionFlowNodeType.RULE_SET,
                                null,
                                null,
                                null,
                                List.of(
                                        ReasonCode.HIGH_AMOUNT,
                                        ReasonCode.NEW_DEVICE,
                                        ReasonCode.FOREIGN_COUNTRY,
                                        ReasonCode.RAPID_REPEAT_TRANSACTIONS,
                                        ReasonCode.BLACKLISTED_IP
                                ),
                                "score-decision",
                                null
                        ),
                        new DecisionFlowNodeDefinition(
                                "score-decision",
                                DecisionFlowNodeType.DECISION,
                                null,
                                null,
                                null,
                                List.of(),
                                null,
                                FlowDecisionStrategy.SCORE_THRESHOLDS
                        )
                ).stream().collect(java.util.stream.Collectors.toMap(DecisionFlowNodeDefinition::nodeId, node -> node))
        );
    }
}
