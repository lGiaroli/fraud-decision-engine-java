package com.portfolio.frauddecisionengine.rules;

import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class ForeignCountryRule implements FraudRule {

    @Override
    public ReasonCode reasonCode() {
        return ReasonCode.FOREIGN_COUNTRY;
    }

    @Override
    public RuleResult evaluate(FraudEvaluationContext context, RuleConfiguration configuration) {
        if (!configuration.stringParameter("homeCountry", "AR").equalsIgnoreCase(context.transaction().country())) {
            return RuleResult.matched(reasonCode(), configuration.weight());
        }
        return RuleResult.notMatched(reasonCode());
    }
}
