package com.portfolio.frauddecisionengine.application.service;

import com.portfolio.frauddecisionengine.audit.FraudAuditService;
import com.portfolio.frauddecisionengine.config.PerformanceProperties;
import com.portfolio.frauddecisionengine.domain.ActiveFraudConfiguration;
import com.portfolio.frauddecisionengine.domain.Decision;
import com.portfolio.frauddecisionengine.domain.FraudAssessment;
import com.portfolio.frauddecisionengine.domain.FraudDecisionAudit;
import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.TransactionData;
import com.portfolio.frauddecisionengine.domain.TransactionStatus;
import com.portfolio.frauddecisionengine.dto.FraudEvaluationRequest;
import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import com.portfolio.frauddecisionengine.entity.TransactionEntity;
import com.portfolio.frauddecisionengine.event.FraudEventService;
import com.portfolio.frauddecisionengine.flow.ActiveDecisionFlow;
import com.portfolio.frauddecisionengine.flow.DecisionFlowResult;
import com.portfolio.frauddecisionengine.mapper.FraudDecisionMapper;
import com.portfolio.frauddecisionengine.mapper.TransactionMapper;
import com.portfolio.frauddecisionengine.repository.FraudDecisionRepository;
import com.portfolio.frauddecisionengine.repository.TransactionRepository;
import com.portfolio.frauddecisionengine.repository.TransactionVelocityQueryRepository;
import io.micrometer.core.instrument.Timer;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudEvaluationService {

    private final TransactionRepository transactionRepository;
    private final FraudDecisionRepository fraudDecisionRepository;
    private final TransactionVelocityQueryRepository transactionVelocityQueryRepository;
    private final KnownDeviceLookupService knownDeviceLookupService;
    private final BlacklistedIpLookupService blacklistedIpLookupService;
    private final TransactionMapper transactionMapper;
    private final FraudDecisionMapper fraudDecisionMapper;
    private final FraudEventService fraudEventService;
    private final FraudAuditService fraudAuditService;
    private final FraudConfigurationService fraudConfigurationService;
    private final DecisionFlowConfigurationService decisionFlowConfigurationService;
    private final DecisionFlowEngine decisionFlowEngine;
    private final FraudMetricsService fraudMetricsService;
    private final PerformanceProperties performanceProperties;
    private final TransactionExecutionLockManager transactionExecutionLockManager;
    private final TransactionFingerprintService transactionFingerprintService;
    private final Clock clock;

    public FraudEvaluationService(
            TransactionRepository transactionRepository,
            FraudDecisionRepository fraudDecisionRepository,
            TransactionVelocityQueryRepository transactionVelocityQueryRepository,
            KnownDeviceLookupService knownDeviceLookupService,
            BlacklistedIpLookupService blacklistedIpLookupService,
            TransactionMapper transactionMapper,
            FraudDecisionMapper fraudDecisionMapper,
            FraudEventService fraudEventService,
            FraudAuditService fraudAuditService,
            FraudConfigurationService fraudConfigurationService,
            DecisionFlowConfigurationService decisionFlowConfigurationService,
            DecisionFlowEngine decisionFlowEngine,
            FraudMetricsService fraudMetricsService,
            PerformanceProperties performanceProperties,
            TransactionExecutionLockManager transactionExecutionLockManager,
            TransactionFingerprintService transactionFingerprintService,
            Clock clock) {
        this.transactionRepository = transactionRepository;
        this.fraudDecisionRepository = fraudDecisionRepository;
        this.transactionVelocityQueryRepository = transactionVelocityQueryRepository;
        this.knownDeviceLookupService = knownDeviceLookupService;
        this.blacklistedIpLookupService = blacklistedIpLookupService;
        this.transactionMapper = transactionMapper;
        this.fraudDecisionMapper = fraudDecisionMapper;
        this.fraudEventService = fraudEventService;
        this.fraudAuditService = fraudAuditService;
        this.fraudConfigurationService = fraudConfigurationService;
        this.decisionFlowConfigurationService = decisionFlowConfigurationService;
        this.decisionFlowEngine = decisionFlowEngine;
        this.fraudMetricsService = fraudMetricsService;
        this.performanceProperties = performanceProperties;
        this.transactionExecutionLockManager = transactionExecutionLockManager;
        this.transactionFingerprintService = transactionFingerprintService;
        this.clock = clock;
    }

    @Transactional
    public FraudAssessment evaluate(FraudEvaluationRequest request) {
        TransactionData transaction = transactionMapper.toDomain(request);
        String requestHash = transactionFingerprintService.createFingerprint(transaction);

        return transactionExecutionLockManager.executeWithLock(
                transaction.transactionId(),
                () -> evaluateWithinTransactionLock(transaction, requestHash)
        );
    }

    private FraudAssessment evaluateWithinTransactionLock(TransactionData transaction, String requestHash) {
        fraudAuditService.logRequestReceived(transaction);

        return transactionRepository.findByTransactionId(transaction.transactionId())
                .map(existingTransaction -> handleReplayOrConflict(existingTransaction, requestHash))
                .orElseGet(() -> evaluateNewTransaction(transaction, requestHash));
    }

    private FraudAssessment handleReplayOrConflict(TransactionEntity existingTransaction, String requestHash) {
        if (!requestHash.equals(existingTransaction.getRequestHash())) {
            throw new com.portfolio.frauddecisionengine.exception.TransactionPayloadConflictException(
                    existingTransaction.getTransactionId());
        }

        FraudAssessment replayedAssessment = fraudDecisionRepository.findByTransactionId(existingTransaction.getTransactionId())
                .map(entity -> new FraudAssessment(
                        entity.getTransactionId(),
                        existingTransaction.getUserId(),
                        entity.getConfigurationVersion(),
                        entity.getFlowId(),
                        entity.getFlowVersion(),
                        entity.getRiskScore(),
                        Decision.valueOf(entity.getDecision()),
                        entity.getReasons().stream().map(ReasonCode::valueOf).toList(),
                        entity.getEvaluatedAt(),
                        entity.getEvaluationTimeMs()
                ))
                .orElseThrow(() -> new IllegalStateException(
                        "Stored transaction '%s' does not have an associated decision"
                                .formatted(existingTransaction.getTransactionId())));

        fraudAuditService.logEvaluationReplayed(replayedAssessment);
        fraudMetricsService.recordReplayMetrics(replayedAssessment);
        return replayedAssessment;
    }

    private FraudAssessment evaluateNewTransaction(TransactionData transaction, String requestHash) {
        Timer.Sample timerSample = fraudMetricsService.startEvaluationTimer();
        long startNanos = System.nanoTime();

        long lookupStartNanos = System.nanoTime();
        ActiveFraudConfiguration activeConfiguration = fraudConfigurationService.getActiveConfiguration();
        ActiveDecisionFlow activeDecisionFlow = decisionFlowConfigurationService.getActiveFlow();
        LocalDateTime evaluatedAt = LocalDateTime.now(clock);
        FraudEvaluationContext context = buildContext(transaction, evaluatedAt, activeConfiguration);
        fraudMetricsService.recordEvaluationPhaseDuration(
                "lookup",
                activeConfiguration.configurationVersion(),
                Duration.ofNanos(System.nanoTime() - lookupStartNanos)
        );

        long rulesStartNanos = System.nanoTime();
        DecisionFlowResult flowResult = decisionFlowEngine.execute(context, activeConfiguration, activeDecisionFlow);
        fraudMetricsService.recordEvaluationPhaseDuration(
                "rules",
                activeConfiguration.configurationVersion(),
                Duration.ofNanos(System.nanoTime() - rulesStartNanos)
        );

        long persistenceStartNanos = System.nanoTime();
        transactionRepository.save(transactionMapper.toEntity(
                transaction,
                requestHash,
                TransactionStatus.COMPLETED,
                evaluatedAt
        ));
        registerKnownDevice(transaction, evaluatedAt, context.knownDevice());

        long evaluationTimeMs = Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
        FraudAssessment finalAssessment = new FraudAssessment(
                transaction.transactionId(),
                transaction.userId(),
                activeConfiguration.configurationVersion(),
                flowResult.flowId(),
                flowResult.flowVersion(),
                flowResult.riskScore(),
                flowResult.decision(),
                flowResult.reasons(),
                evaluatedAt,
                evaluationTimeMs
        );

        fraudDecisionRepository.save(fraudDecisionMapper.toEntity(finalAssessment));
        FraudDecisionAudit finalAudit = buildAudit(finalAssessment, activeConfiguration, flowResult);
        FraudEventEntity eventEntity = fraudEventService.storeTransactionEvaluated(finalAssessment, finalAudit);
        fraudMetricsService.recordEvaluationPhaseDuration(
                "persistence",
                activeConfiguration.configurationVersion(),
                Duration.ofNanos(System.nanoTime() - persistenceStartNanos)
        );
        fraudAuditService.logEvaluationCompleted(finalAssessment, finalAudit, eventEntity.getId());
        fraudMetricsService.recordRuleMetrics(flowResult.ruleEvaluations());
        fraudMetricsService.recordFlowMetrics(flowResult);
        fraudMetricsService.recordDecisionMetrics(timerSample, finalAssessment);

        if (finalAssessment.evaluationTimeMs() >= performanceProperties.getSlowEvaluationThresholdMs()) {
            fraudAuditService.logSlowEvaluation(
                    finalAssessment,
                    finalAudit,
                    performanceProperties.getSlowEvaluationThresholdMs()
            );
        }

        return finalAssessment;
    }

    private FraudEvaluationContext buildContext(
            TransactionData transaction,
            LocalDateTime evaluatedAt,
            ActiveFraudConfiguration activeConfiguration) {
        boolean knownDevice = knownDeviceLookupService.isKnownDevice(transaction.userId(), transaction.deviceId());
        boolean blacklistedIp = blacklistedIpLookupService.isBlacklisted(transaction.ipAddress());
        long recentTransactionCount = resolveRecentTransactionCount(transaction, evaluatedAt, activeConfiguration);

        return new FraudEvaluationContext(
                transaction,
                knownDevice,
                blacklistedIp,
                recentTransactionCount,
                evaluatedAt
        );
    }

    private long resolveRecentTransactionCount(
            TransactionData transaction,
            LocalDateTime evaluatedAt,
            ActiveFraudConfiguration activeConfiguration) {
        return activeConfiguration.findRule(ReasonCode.RAPID_REPEAT_TRANSACTIONS)
                .filter(RuleConfiguration::enabled)
                .map(configuration -> {
                    int transactionCountThreshold = configuration.intParameter("transactionCountThreshold", 3);
                    LocalDateTime cutoff = evaluatedAt.minusMinutes(configuration.intParameter("lookbackMinutes", 5));
                    return transactionVelocityQueryRepository.countRecentTransactionsUpToLimit(
                            transaction.userId(),
                            cutoff,
                            transactionCountThreshold
                    );
                })
                .orElse(0L);
    }

    private FraudDecisionAudit buildAudit(
            FraudAssessment assessment,
            ActiveFraudConfiguration activeConfiguration,
            DecisionFlowResult flowResult) {
        return new FraudDecisionAudit(
                assessment.transactionId(),
                assessment.userId(),
                assessment.configurationVersion(),
                activeConfiguration.thresholds().reviewThreshold(),
                activeConfiguration.thresholds().rejectThreshold(),
                assessment.riskScore(),
                assessment.decision(),
                flowResult.ruleEvaluations(),
                flowResult.decisionFlowTrace(),
                assessment.evaluatedAt(),
                assessment.evaluationTimeMs()
        );
    }

    private void registerKnownDevice(TransactionData transaction, LocalDateTime evaluatedAt, boolean knownDevice) {
        if (!knownDevice) {
            knownDeviceLookupService.rememberKnownDevice(
                    transaction.userId(),
                    transaction.deviceId(),
                    evaluatedAt
            );
        }
    }

}
