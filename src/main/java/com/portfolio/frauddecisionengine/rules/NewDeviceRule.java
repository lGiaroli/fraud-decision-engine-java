package com.portfolio.frauddecisionengine.rules;

import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class NewDeviceRule implements FraudRule {

    @Override
    public ReasonCode reasonCode() {
        return ReasonCode.NEW_DEVICE;
    }

    @Override
    public RuleResult evaluate(FraudEvaluationContext context, RuleConfiguration configuration) {
        if (!context.knownDevice()) {
            return RuleResult.matched(reasonCode(), configuration.weight());
        }
        return RuleResult.notMatched(reasonCode());
    }
}
