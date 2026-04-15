package com.portfolio.frauddecisionengine.rules;

import static org.assertj.core.api.Assertions.assertThat;

import com.portfolio.frauddecisionengine.domain.CustomerType;
import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import com.portfolio.frauddecisionengine.domain.TransactionData;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FraudRulesTest {

    private final HighAmountRule highAmountRule = new HighAmountRule();
    private final RapidRepeatTransactionsRule rapidRepeatTransactionsRule = new RapidRepeatTransactionsRule();
    private final BlacklistedIpRule blacklistedIpRule = new BlacklistedIpRule();
    private final MissingAtaDocumentationRule missingAtaDocumentationRule = new MissingAtaDocumentationRule();

    @Test
    void shouldTriggerHighAmountRule() {
        RuleResult result = highAmountRule.evaluate(
                context(new BigDecimal("100001"), true, false, 0, "AR"),
                new RuleConfiguration(ReasonCode.HIGH_AMOUNT, 1, true, 30, Map.of("amountThreshold", "100000"))
        );

        assertThat(result.matched()).isTrue();
        assertThat(result.reasonCode()).isEqualTo(ReasonCode.HIGH_AMOUNT);
        assertThat(result.score()).isEqualTo(30);
    }

    @Test
    void shouldTriggerRapidRepeatTransactionsRuleWhenCurrentTransactionBecomesFourthInWindow() {
        RuleResult result = rapidRepeatTransactionsRule.evaluate(
                context(new BigDecimal("1000"), true, false, 3, "AR"),
                new RuleConfiguration(ReasonCode.RAPID_REPEAT_TRANSACTIONS, 1, true, 30, Map.of(
                        "transactionCountThreshold", "3",
                        "lookbackMinutes", "5"
                ))
        );

        assertThat(result.matched()).isTrue();
        assertThat(result.reasonCode()).isEqualTo(ReasonCode.RAPID_REPEAT_TRANSACTIONS);
        assertThat(result.score()).isEqualTo(30);
    }

    @Test
    void shouldTriggerBlacklistedIpRule() {
        RuleResult result = blacklistedIpRule.evaluate(
                context(new BigDecimal("1000"), true, true, 0, "AR"),
                new RuleConfiguration(ReasonCode.BLACKLISTED_IP, 1, true, 40, Map.of())
        );

        assertThat(result.matched()).isTrue();
        assertThat(result.reasonCode()).isEqualTo(ReasonCode.BLACKLISTED_IP);
        assertThat(result.score()).isEqualTo(40);
    }

    @Test
    void shouldTriggerMissingAtaDocumentationRule() {
        RuleResult result = missingAtaDocumentationRule.evaluate(
                ataContext(Map.of("ATA_DOCUMENTATION", false)),
                new RuleConfiguration(ReasonCode.MISSING_ATA_DOCUMENTATION, 1, true, 45, Map.of(
                        "documentFlag", "ATA_DOCUMENTATION"
                ))
        );

        assertThat(result.matched()).isTrue();
        assertThat(result.reasonCode()).isEqualTo(ReasonCode.MISSING_ATA_DOCUMENTATION);
        assertThat(result.score()).isEqualTo(45);
    }

    private FraudEvaluationContext context(
            BigDecimal amount,
            boolean knownDevice,
            boolean blacklistedIp,
            long recentTransactionCount,
            String country) {
        return new FraudEvaluationContext(
                new TransactionData(
                        "tx-1",
                        "user-1",
                        amount,
                        "ARS",
                        "MERC-01",
                        "WEB",
                        country,
                        "dev-1",
                        "192.168.0.1",
                        CustomerType.STANDARD,
                        Map.of()
                ),
                knownDevice,
                blacklistedIp,
                recentTransactionCount,
                LocalDateTime.of(2026, 4, 15, 10, 22)
        );
    }

    private FraudEvaluationContext ataContext(Map<String, Boolean> documentFlags) {
        return new FraudEvaluationContext(
                new TransactionData(
                        "tx-ata-1",
                        "user-ata",
                        new BigDecimal("1500"),
                        "ARS",
                        "MERC-01",
                        "WEB",
                        "AR",
                        "dev-ata",
                        "192.168.0.2",
                        CustomerType.ATA,
                        documentFlags
                ),
                true,
                false,
                0,
                LocalDateTime.of(2026, 4, 15, 10, 22)
        );
    }
}
