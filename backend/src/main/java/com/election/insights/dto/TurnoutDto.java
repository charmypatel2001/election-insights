package com.election.insights.dto;

import lombok.Builder;

@Builder
public record TurnoutDto(
        String state,
        double avgTurnoutPct,
        long totalVotesPolled,
        long totalElectors
) {}
