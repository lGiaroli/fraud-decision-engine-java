package com.portfolio.frauddecisionengine.rules;

import com.portfolio.frauddecisionengine.domain.CustomerType;
import com.portfolio.frauddecisionengine.domain.FraudEvaluationContext;
import com.portfolio.frauddecisionengine.domain.ReasonCode;
import com.portfolio.frauddecisionengine.domain.RuleConfiguration;
import com.portfolio.frauddecisionengine.domain.RuleResult;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(6)
public class MissingAtaDocumentationRule implements FraudRule {

    private static final String DEFAULT_DOCUMENT_FLAG = "ATA_DOCUMENTATION";

    @Override
    public ReasonCode reasonCode() {
        return ReasonCode.MISSING_ATA_DOCUMENTATION;
    }

    @Override
    public RuleResult evaluate(FraudEvaluationContext context, RuleConfiguration configuration) {
        if (context.customerType() != CustomerType.ATA) {
            return RuleResult.notMatched(reasonCode());
        }

        String documentFlag = configuration.stringParameter("documentFlag", DEFAULT_DOCUMENT_FLAG);
        if (!context.hasDocumentFlag(documentFlag)) {
            return RuleResult.matched(reasonCode(), configuration.weight());
        }

        return RuleResult.notMatched(reasonCode());
    }
}
