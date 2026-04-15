package com.portfolio.frauddecisionengine.domain;

public enum Decision {
    APPROVE,
    REVIEW,
    REJECT;

    public static Decision fromScore(int riskScore) {
        if (riskScore >= 70) {
            return REJECT;
        }
        if (riskScore >= 40) {
            return REVIEW;
        }
        return APPROVE;
    }
}

