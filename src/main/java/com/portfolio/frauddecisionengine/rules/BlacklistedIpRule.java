package com.portfolio.frauddecisionengine.rules;

import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(5)
public class BlacklistedIpRule implements FraudRule {

    @Override
    public ReasonCode reasonCode() {
        return ReasonCode.BLACKLISTED_IP;
    }

    @Override
    public RuleResult evaluate(FraudEvaluationContext context, RuleConfiguration configuration) {
        if (context.blacklistedIp()) {
            return RuleResult.matched(reasonCode(), configuration.weight());
        }
        return RuleResult.notMatched(reasonCode());
    }
}
