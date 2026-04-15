package com.portfolio.frauddecisionengine.rules;

import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(4)
public class RapidRepeatTransactionsRule implements FraudRule {

    @Override
    public ReasonCode reasonCode() {
        return ReasonCode.RAPID_REPEAT_TRANSACTIONS;
    }

    @Override
    public RuleResult evaluate(FraudEvaluationContext context, RuleConfiguration configuration) {
        if (context.recentTransactionCount() >= configuration.intParameter("transactionCountThreshold", 3)) {
            return RuleResult.matched(reasonCode(), configuration.weight());
        }
        return RuleResult.notMatched(reasonCode());
    }
}
