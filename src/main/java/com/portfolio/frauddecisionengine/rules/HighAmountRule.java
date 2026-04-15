package com.portfolio.frauddecisionengine.rules;

import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class HighAmountRule implements FraudRule {

    @Override
    public ReasonCode reasonCode() {
        return ReasonCode.HIGH_AMOUNT;
    }

    @Override
    public RuleResult evaluate(FraudEvaluationContext context, RuleConfiguration configuration) {
        if (context.transaction().amount().compareTo(configuration.decimalParameter("amountThreshold")) > 0) {
            return RuleResult.matched(reasonCode(), configuration.weight());
        }
        return RuleResult.notMatched(reasonCode());
    }
}
