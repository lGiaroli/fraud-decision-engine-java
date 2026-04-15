package com.portfolio.frauddecisionengine.domain;

public record DecisionThresholdConfiguration(
        int configurationVersion,
        int reviewThreshold,
        int rejectThreshold
) {

    public Decision decide(int riskScore) {
        if (riskScore >= rejectThreshold) {
            return Decision.REJECT;
        }
        if (riskScore >= reviewThreshold) {
            return Decision.REVIEW;
        }
        return Decision.APPROVE;
    }
}

