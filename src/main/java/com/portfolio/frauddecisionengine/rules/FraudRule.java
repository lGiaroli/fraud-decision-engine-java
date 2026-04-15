package com.portfolio.frauddecisionengine.rules;

import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;

public interface FraudRule {

    ReasonCode reasonCode();

    RuleResult evaluate(FraudEvaluationContext context, RuleConfiguration configuration);
}
