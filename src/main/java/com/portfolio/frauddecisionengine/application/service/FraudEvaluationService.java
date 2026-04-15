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
import com.portfolio.frauddecisionengine.domain.RuleEvaluationTrace;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import com.portfolio.frauddecisionengine.domain.TransactionData;
import com.portfolio.frauddecisionengine.domain.TransactionStatus;
import com.portfolio.frauddecisionengine.dto.FraudEvaluationRequest;
import com.portfolio.frauddecisionengine.entity.FraudEventEntity;
import com.portfolio.frauddecisionengine.entity.TransactionEntity;
import com.portfolio.frauddecisionengine.event.FraudEventService;
import com.portfolio.frauddecisionengine.mapper.FraudDecisionMapper;
import com.portfolio.frauddecisionengine.mapper.TransactionMapper;
import com.portfolio.frauddecisionengine.repository.FraudDecisionRepository;
import com.portfolio.frauddecisionengine.repository.TransactionRepository;
import com.portfolio.frauddecisionengine.rules.FraudRule;
import io.micrometer.core.instrument.Timer;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudEvaluationService {

    private final List<FraudRule> fraudRules;
    private final TransactionRepository transactionRepository;
    private final FraudDecisionRepository fraudDecisionRepository;
    private final KnownDeviceLookupService knownDeviceLookupService;
    private final BlacklistedIpLookupService blacklistedIpLookupService;
    private final TransactionMapper transactionMapper;
    private final FraudDecisionMapper fraudDecisionMapper;
    private final FraudEventService fraudEventService;
    private final FraudAuditService fraudAuditService;
    private final FraudConfigurationService fraudConfigurationService;
    private final FraudMetricsService fraudMetricsService;
    private final PerformanceProperties performanceProperties;
    private final TransactionExecutionLockManager transactionExecutionLockManager;
    private final TransactionFingerprintService transactionFingerprintService;
    private final Clock clock;

    public FraudEvaluationService(
            List<FraudRule> fraudRules,
            TransactionRepository transactionRepository,
            FraudDecisionRepository fraudDecisionRepository,
            KnownDeviceLookupService knownDeviceLookupService,
            BlacklistedIpLookupService blacklistedIpLookupService,
            TransactionMapper transactionMapper,
            FraudDecisionMapper fraudDecisionMapper,
            FraudEventService fraudEventService,
            FraudAuditService fraudAuditService,
            FraudConfigurationService fraudConfigurationService,
            FraudMetricsService fraudMetricsService,
            PerformanceProperties performanceProperties,
            TransactionExecutionLockManager transactionExecutionLockManager,
            TransactionFingerprintService transactionFingerprintService,
            Clock clock) {
        this.fraudRules = fraudRules;
        this.transactionRepository = transactionRepository;
        this.fraudDecisionRepository = fraudDecisionRepository;
        this.knownDeviceLookupService = knownDeviceLookupService;
        this.blacklistedIpLookupService = blacklistedIpLookupService;
        this.transactionMapper = transactionMapper;
        this.fraudDecisionMapper = fraudDecisionMapper;
        this.fraudEventService = fraudEventService;
        this.fraudAuditService = fraudAuditService;
        this.fraudConfigurationService = fraudConfigurationService;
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
        LocalDateTime evaluatedAt = LocalDateTime.now(clock);
        FraudEvaluationContext context = buildContext(transaction, evaluatedAt, activeConfiguration);
        fraudMetricsService.recordEvaluationPhaseDuration(
                "lookup",
                activeConfiguration.configurationVersion(),
                Duration.ofNanos(System.nanoTime() - lookupStartNanos)
        );

        long rulesStartNanos = System.nanoTime();
        List<RuleEvaluationTrace> ruleEvaluations = evaluateRules(context, activeConfiguration);
        List<RuleResult> matchedRules = matchedRules(ruleEvaluations);
        fraudMetricsService.recordEvaluationPhaseDuration(
                "rules",
                activeConfiguration.configurationVersion(),
                Duration.ofNanos(System.nanoTime() - rulesStartNanos)
        );

        int riskScore = matchedRules.stream()
                .mapToInt(RuleResult::score)
                .sum();

        Decision decision = activeConfiguration.thresholds().decide(riskScore);

        long persistenceStartNanos = System.nanoTime();
        transactionRepository.save(transactionMapper.toEntity(
                transaction,
                requestHash,
                TransactionStatus.COMPLETED,
                evaluatedAt
        ));
        registerKnownDevice(transaction, evaluatedAt, context.knownDevice());

        List<ReasonCode> reasons = matchedRules.stream()
                .map(RuleResult::reasonCode)
                .toList();

        long evaluationTimeMs = Duration.ofNanos(System.nanoTime() - startNanos).toMillis();
        FraudAssessment finalAssessment = new FraudAssessment(
                transaction.transactionId(),
                transaction.userId(),
                activeConfiguration.configurationVersion(),
                riskScore,
                decision,
                reasons,
                evaluatedAt,
                evaluationTimeMs
        );

        fraudDecisionRepository.save(fraudDecisionMapper.toEntity(finalAssessment));
        FraudDecisionAudit finalAudit = buildAudit(finalAssessment, activeConfiguration, ruleEvaluations);
        FraudEventEntity eventEntity = fraudEventService.storeTransactionEvaluated(finalAssessment, finalAudit);
        fraudMetricsService.recordEvaluationPhaseDuration(
                "persistence",
                activeConfiguration.configurationVersion(),
                Duration.ofNanos(System.nanoTime() - persistenceStartNanos)
        );
        fraudAuditService.logEvaluationCompleted(finalAssessment, finalAudit, eventEntity.getId());
        fraudMetricsService.recordRuleMetrics(ruleEvaluations);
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
                    LocalDateTime cutoff = evaluatedAt.minusMinutes(configuration.intParameter("lookbackMinutes", 5));
                    return transactionRepository.countByUserIdAndCreatedAtAfter(transaction.userId(), cutoff);
                })
                .orElse(0L);
    }

    private List<RuleEvaluationTrace> evaluateRules(
            FraudEvaluationContext context,
            ActiveFraudConfiguration activeConfiguration) {
        return fraudRules.stream()
                .map(rule -> activeConfiguration.findRule(rule.reasonCode())
                        .map(configuration -> evaluateRule(rule, context, configuration))
                        .orElse(null))
                .filter(result -> result != null)
                .toList();
    }

    private RuleEvaluationTrace evaluateRule(
            FraudRule rule,
            FraudEvaluationContext context,
            RuleConfiguration configuration) {
        if (!configuration.enabled()) {
            return new RuleEvaluationTrace(
                    rule.reasonCode(),
                    configuration.configurationVersion(),
                    false,
                    false,
                    configuration.weight(),
                    0,
                    0,
                    configuration.parameters()
            );
        }

        long startedAt = System.nanoTime();
        RuleResult result = rule.evaluate(context, configuration);
        long executionTimeMicros = Duration.ofNanos(System.nanoTime() - startedAt).toNanos() / 1_000;
        RuleEvaluationTrace trace = new RuleEvaluationTrace(
                rule.reasonCode(),
                configuration.configurationVersion(),
                true,
                result.matched(),
                configuration.weight(),
                result.matched() ? result.score() : 0,
                executionTimeMicros,
                configuration.parameters()
        );

        if (Duration.ofNanos(executionTimeMicros * 1_000).toMillis() >= performanceProperties.getSlowRuleThresholdMs()) {
            fraudAuditService.logSlowRule(
                    context.transaction().transactionId(),
                    trace,
                    performanceProperties.getSlowRuleThresholdMs()
            );
        }

        return trace;
    }

    private List<RuleResult> matchedRules(List<RuleEvaluationTrace> ruleEvaluations) {
        return ruleEvaluations.stream()
                .filter(RuleEvaluationTrace::matched)
                .map(trace -> RuleResult.matched(trace.reasonCode(), trace.contributedScore()))
                .toList();
    }

    private FraudDecisionAudit buildAudit(
            FraudAssessment assessment,
            ActiveFraudConfiguration activeConfiguration,
            List<RuleEvaluationTrace> ruleEvaluations) {
        return new FraudDecisionAudit(
                assessment.transactionId(),
                assessment.userId(),
                assessment.configurationVersion(),
                activeConfiguration.thresholds().reviewThreshold(),
                activeConfiguration.thresholds().rejectThreshold(),
                assessment.riskScore(),
                assessment.decision(),
                ruleEvaluations,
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
