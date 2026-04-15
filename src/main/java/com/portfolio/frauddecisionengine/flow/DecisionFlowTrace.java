package com.portfolio.frauddecisionengine.flow;

import java.util.List;

public record DecisionFlowTrace(
        String flowId,
        int flowVersion,
        List<DecisionFlowTraceStep> steps
) {

    public DecisionFlowTrace {
        steps = List.copyOf(steps);
    }
}
