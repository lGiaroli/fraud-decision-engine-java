package com.portfolio.frauddecisionengine.domain;

public record RuleResult(ReasonCode reasonCode, int score, boolean matched) {

    public static RuleResult matched(ReasonCode reasonCode, int score) {
        return new RuleResult(reasonCode, score, true);
    }

    public static RuleResult notMatched(ReasonCode reasonCode) {
        return new RuleResult(reasonCode, 0, false);
    }
}

