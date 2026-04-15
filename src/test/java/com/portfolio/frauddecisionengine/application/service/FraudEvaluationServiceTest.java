package com.portfolio.frauddecisionengine.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.frauddecisionengine.audit.FraudAuditService;
import com.portfolio.frauddecisionengine.config.PerformanceProperties;
import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.domain.CustomerType;
import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.DecisionThresholdConfiguration;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.TransactionStatus;
import com.portfolio.frauddecisionengine.dto.FraudEvaluationRequest;
import com.portfolio.frauddecisionengine.entity.FraudDecisionEntity;
import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import com.portfolio.frauddecisionengine.entity.KnownDeviceEntity;
import com.portfolio.frauddecisionengine.entity.TransactionEntity;
import com.portfolio.frauddecisionengine.event.EventAggregateType;
import com.portfolio.frauddecisionengine.event.EventPublicationStatus;
import com.portfolio.frauddecisionengine.event.FraudEventService;
import com.portfolio.frauddecisionengine.exception.TransactionPayloadConflictException;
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
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FraudEvaluationServiceTest {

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

    private TransactionExecutionLockManager transactionExecutionLockManager;
    private TransactionFingerprintService transactionFingerprintService;
    private SimpleMeterRegistry meterRegistry;

    private FraudEvaluationService fraudEvaluationService;

    @BeforeEach
    void setUp() {
        List<FraudRule> rules = List.of(
                new HighAmountRule(),
                new NewDeviceRule(),
                new ForeignCountryRule(),
                new RapidRepeatTransactionsRule(),
                new BlacklistedIpRule(),
                new MissingAtaDocumentationRule()
        );

        Clock clock = Clock.fixed(Instant.parse("2026-04-15T10:22:00Z"), ZoneOffset.UTC);
        transactionExecutionLockManager = new TransactionExecutionLockManager();
        transactionFingerprintService = new TransactionFingerprintService();
        meterRegistry = new SimpleMeterRegistry();
        PerformanceProperties performanceProperties = new PerformanceProperties();
        RuleExecutionService ruleExecutionService = new RuleExecutionService(
                rules,
                fraudAuditService,
                performanceProperties
        );
        DecisionFlowEngine decisionFlowEngine = new DecisionFlowEngine(ruleExecutionService);

        fraudEvaluationService = new FraudEvaluationService(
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
                decisionFlowEngine,
                new FraudMetricsService(meterRegistry),
                performanceProperties,
                transactionExecutionLockManager,
                transactionFingerprintService,
                clock
        );

        lenient().when(transactionRepository.save(any(TransactionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(fraudDecisionRepository.save(any(FraudDecisionEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(knownDeviceRepository.save(any(KnownDeviceEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(fraudEventService.storeTransactionEvaluated(any(FraudAssessment.class), any()))
                .thenReturn(new FraudEventEntity(
                        99L,
                        "evt-99",
                        EventAggregateType.TRANSACTION,
                        "tx-any",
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
        lenient().when(decisionFlowConfigurationService.getActiveFlow()).thenReturn(defaultDecisionFlow());
    }

    @Test
    void shouldApproveLowRiskTransaction() {
        FraudEvaluationRequest request = request("tx-approve", "user-55", "1500", "AR", "dev-001", "192.168.0.10");

        when(transactionRepository.findByTransactionId("tx-approve")).thenReturn(java.util.Optional.empty());
        when(fraudConfigurationService.getActiveConfiguration()).thenReturn(defaultConfiguration(1, 40, 70));
        when(knownDeviceRepository.existsByUserIdAndDeviceId("user-55", "dev-001")).thenReturn(true);
        when(blacklistedIpRepository.existsByIpAddress("192.168.0.10")).thenReturn(false);
        when(transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(any(), any(), anyInt())).thenReturn(0L);

        FraudAssessment result = fraudEvaluationService.evaluate(request);

        assertThat(result.decision()).isEqualTo(Decision.APPROVE);
        assertThat(result.configurationVersion()).isEqualTo(1);
        assertThat(result.flowId()).isEqualTo("customer-segment-fraud-flow");
        assertThat(result.flowVersion()).isEqualTo(1);
        assertThat(result.riskScore()).isZero();
        assertThat(result.reasons()).isEmpty();
    }

    @Test
    void shouldReviewTransactionWhenMediumRiskRulesMatch() {
        FraudEvaluationRequest request = request("tx-review", "user-99", "250000", "AR", "dev-new", "192.168.0.11");

        when(transactionRepository.findByTransactionId("tx-review")).thenReturn(java.util.Optional.empty());
        when(fraudConfigurationService.getActiveConfiguration()).thenReturn(defaultConfiguration(1, 40, 70));
        when(knownDeviceRepository.existsByUserIdAndDeviceId("user-99", "dev-new")).thenReturn(false);
        when(blacklistedIpRepository.existsByIpAddress("192.168.0.11")).thenReturn(false);
        when(transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(any(), any(), anyInt())).thenReturn(0L);

        FraudAssessment result = fraudEvaluationService.evaluate(request);

        assertThat(result.decision()).isEqualTo(Decision.REVIEW);
        assertThat(result.riskScore()).isEqualTo(50);
        assertThat(result.reasons()).containsExactly(ReasonCode.HIGH_AMOUNT, ReasonCode.NEW_DEVICE);
        Counter decisionCounter = meterRegistry.get("fraud.evaluation.total")
                .tag("decision", "REVIEW")
                .tag("flowId", "customer-segment-fraud-flow")
                .tag("flowVersion", "1")
                .counter();
        Counter matchedHighAmount = meterRegistry.get("fraud.rule.triggered.total")
                .tag("rule", "HIGH_AMOUNT")
                .counter();
        Counter flowCounter = meterRegistry.get("fraud.flow.execution.total")
                .tag("flowId", "customer-segment-fraud-flow")
                .tag("flowVersion", "1")
                .tag("decision", "REVIEW")
                .counter();
        Timer ruleTimer = meterRegistry.get("fraud.rule.duration")
                .tag("rule", "HIGH_AMOUNT")
                .timer();
        Timer decisionTimer = meterRegistry.get("fraud.evaluation.duration")
                .tag("decision", "REVIEW")
                .tag("flowId", "customer-segment-fraud-flow")
                .tag("flowVersion", "1")
                .timer();
        Timer lookupTimer = meterRegistry.get("fraud.evaluation.phase.duration")
                .tag("phase", "lookup")
                .timer();
        Timer rulesTimer = meterRegistry.get("fraud.evaluation.phase.duration")
                .tag("phase", "rules")
                .timer();
        Timer persistenceTimer = meterRegistry.get("fraud.evaluation.phase.duration")
                .tag("phase", "persistence")
                .timer();

        assertThat(decisionCounter.count()).isEqualTo(1.0d);
        assertThat(matchedHighAmount.count()).isEqualTo(1.0d);
        assertThat(flowCounter.count()).isEqualTo(1.0d);
        assertThat(ruleTimer.count()).isGreaterThanOrEqualTo(1L);
        assertThat(decisionTimer.count()).isEqualTo(1L);
        assertThat(lookupTimer.count()).isEqualTo(1L);
        assertThat(rulesTimer.count()).isEqualTo(1L);
        assertThat(persistenceTimer.count()).isEqualTo(1L);
        verify(knownDeviceRepository).save(any(KnownDeviceEntity.class));
    }

    @Test
    void shouldRejectTransactionWhenRiskScoreReachesThreshold() {
        FraudEvaluationRequest request = request("tx-reject", "user-101", "250000", "BR", "dev-new", "192.168.0.15");

        when(transactionRepository.findByTransactionId("tx-reject")).thenReturn(java.util.Optional.empty());
        when(fraudConfigurationService.getActiveConfiguration()).thenReturn(defaultConfiguration(1, 40, 70));
        when(knownDeviceRepository.existsByUserIdAndDeviceId("user-101", "dev-new")).thenReturn(false);
        when(blacklistedIpRepository.existsByIpAddress("192.168.0.15")).thenReturn(false);
        when(transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(any(), any(), anyInt())).thenReturn(0L);

        FraudAssessment result = fraudEvaluationService.evaluate(request);

        assertThat(result.decision()).isEqualTo(Decision.REJECT);
        assertThat(result.riskScore()).isEqualTo(75);
        assertThat(result.reasons()).containsExactly(
                ReasonCode.HIGH_AMOUNT,
                ReasonCode.NEW_DEVICE,
                ReasonCode.FOREIGN_COUNTRY
        );
    }

    @Test
    void shouldRouteAtaCustomerThroughDocumentaryBranch() {
        FraudEvaluationRequest request = new FraudEvaluationRequest(
                "tx-ata-review",
                "user-ata",
                new BigDecimal("1500"),
                "ARS",
                "MERC-01",
                "WEB",
                "AR",
                "dev-ata",
                "192.168.0.25",
                CustomerType.ATA,
                Map.of("ATA_DOCUMENTATION", false)
        );

        when(transactionRepository.findByTransactionId("tx-ata-review")).thenReturn(java.util.Optional.empty());
        when(fraudConfigurationService.getActiveConfiguration()).thenReturn(defaultConfiguration(1, 40, 70));
        when(knownDeviceRepository.existsByUserIdAndDeviceId("user-ata", "dev-ata")).thenReturn(true);
        when(blacklistedIpRepository.existsByIpAddress("192.168.0.25")).thenReturn(false);
        when(transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(any(), any(), anyInt())).thenReturn(0L);

        FraudAssessment result = fraudEvaluationService.evaluate(request);

        assertThat(result.decision()).isEqualTo(Decision.REVIEW);
        assertThat(result.riskScore()).isEqualTo(45);
        assertThat(result.reasons()).containsExactly(ReasonCode.MISSING_ATA_DOCUMENTATION);
    }

    @Test
    void shouldIgnoreDisabledRule() {
        FraudEvaluationRequest request = request("tx-disabled-rule", "user-88", "250000", "AR", "dev-001", "192.168.0.10");

        when(transactionRepository.findByTransactionId("tx-disabled-rule")).thenReturn(java.util.Optional.empty());
        when(fraudConfigurationService.getActiveConfiguration()).thenReturn(configurationWithHighAmountDisabled());
        when(knownDeviceRepository.existsByUserIdAndDeviceId("user-88", "dev-001")).thenReturn(true);
        when(blacklistedIpRepository.existsByIpAddress("192.168.0.10")).thenReturn(false);
        when(transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(any(), any(), anyInt())).thenReturn(0L);

        FraudAssessment result = fraudEvaluationService.evaluate(request);

        assertThat(result.decision()).isEqualTo(Decision.APPROVE);
        assertThat(result.riskScore()).isZero();
        assertThat(result.reasons()).isEmpty();
    }

    @Test
    void shouldUseCustomDecisionThresholds() {
        FraudEvaluationRequest request = request("tx-custom-thresholds", "user-101", "250000", "BR", "dev-new", "192.168.0.15");

        when(transactionRepository.findByTransactionId("tx-custom-thresholds")).thenReturn(java.util.Optional.empty());
        when(fraudConfigurationService.getActiveConfiguration()).thenReturn(defaultConfiguration(2, 50, 80));
        when(knownDeviceRepository.existsByUserIdAndDeviceId("user-101", "dev-new")).thenReturn(false);
        when(blacklistedIpRepository.existsByIpAddress("192.168.0.15")).thenReturn(false);
        when(transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(any(), any(), anyInt())).thenReturn(0L);

        FraudAssessment result = fraudEvaluationService.evaluate(request);

        assertThat(result.configurationVersion()).isEqualTo(2);
        assertThat(result.riskScore()).isEqualTo(75);
        assertThat(result.decision()).isEqualTo(Decision.REVIEW);
    }

    @Test
    void shouldReturnStoredDecisionForIdempotentReplay() {
        FraudEvaluationRequest request = request("tx-replay", "user-55", "1200", "AR", "dev-001", "192.168.0.10");
        String fingerprint = transactionFingerprintService.createFingerprint(new TransactionMapper().toDomain(request));

        when(transactionRepository.findByTransactionId("tx-replay"))
                .thenReturn(java.util.Optional.of(new TransactionEntity(
                        10L,
                        "tx-replay",
                        "user-55",
                        new BigDecimal("1200"),
                        "ARS",
                        "MERC-01",
                        "WEB",
                        "AR",
                        "dev-001",
                        "192.168.0.10",
                        "STANDARD",
                        Map.of(),
                        fingerprint,
                        TransactionStatus.COMPLETED,
                        LocalDateTime.of(2026, 4, 15, 10, 20)
                )));
        when(fraudDecisionRepository.findByTransactionId("tx-replay"))
                .thenReturn(java.util.Optional.of(new FraudDecisionEntity(
                        50L,
                        "tx-replay",
                        20,
                        1,
                        "customer-segment-fraud-flow",
                        1,
                        "APPROVE",
                        "APPROVE",
                        "NOT_REQUIRED",
                        null,
                        null,
                        null,
                        List.of("NEW_DEVICE"),
                        LocalDateTime.of(2026, 4, 15, 10, 22),
                        null,
                        11
                )));

        FraudAssessment result = fraudEvaluationService.evaluate(request);

        assertThat(result.transactionId()).isEqualTo("tx-replay");
        assertThat(result.decision()).isEqualTo(Decision.APPROVE);
        assertThat(result.riskScore()).isEqualTo(20);
        assertThat(result.reasons()).containsExactly(ReasonCode.NEW_DEVICE);
        Counter replayCounter = meterRegistry.get("fraud.evaluation.replay.total")
                .tag("decision", "APPROVE")
                .tag("flowId", "customer-segment-fraud-flow")
                .tag("flowVersion", "1")
                .counter();
        assertThat(replayCounter.count()).isEqualTo(1.0d);
    }

    @Test
    void shouldRejectSameTransactionIdWithDifferentPayload() {
        FraudEvaluationRequest request = request("tx-conflict", "user-55", "1200", "AR", "dev-001", "192.168.0.10");

        when(transactionRepository.findByTransactionId("tx-conflict"))
                .thenReturn(java.util.Optional.of(new TransactionEntity(
                        11L,
                        "tx-conflict",
                        "user-55",
                        new BigDecimal("9999"),
                        "ARS",
                        "MERC-01",
                        "WEB",
                        "AR",
                        "dev-other",
                        "192.168.0.99",
                        "STANDARD",
                        Map.of(),
                        "another-hash",
                        TransactionStatus.COMPLETED,
                        LocalDateTime.of(2026, 4, 15, 10, 20)
                )));

        assertThatThrownBy(() -> fraudEvaluationService.evaluate(request))
                .isInstanceOf(TransactionPayloadConflictException.class)
                .hasMessageContaining("tx-conflict");
    }

    private FraudEvaluationRequest request(
            String transactionId,
            String userId,
            String amount,
            String country,
            String deviceId,
            String ipAddress) {
        return new FraudEvaluationRequest(
                transactionId,
                userId,
                new BigDecimal(amount),
                "ARS",
                "MERC-01",
                "WEB",
                country,
                deviceId,
                ipAddress,
                null,
                Map.of()
        );
    }

    private ActiveFraudConfiguration defaultConfiguration(int version, int reviewThreshold, int rejectThreshold) {
        return new ActiveFraudConfiguration(
                version,
                new DecisionThresholdConfiguration(version, reviewThreshold, rejectThreshold),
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

    private ActiveFraudConfiguration configurationWithHighAmountDisabled() {
        int version = 3;
        return new ActiveFraudConfiguration(
                version,
                new DecisionThresholdConfiguration(version, 40, 70),
                List.of(
                        new RuleConfiguration(ReasonCode.HIGH_AMOUNT, version, false, 30, java.util.Map.of("amountThreshold", "100000")),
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
