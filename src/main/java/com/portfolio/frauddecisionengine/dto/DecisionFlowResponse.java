package com.portfolio.frauddecisionengine.dto;

import java.util.List;

public record DecisionFlowResponse(
        String flowId,
        int flowVersion,
        String startNodeId,
        List<DecisionFlowNodeResponse> nodes
) {
}
