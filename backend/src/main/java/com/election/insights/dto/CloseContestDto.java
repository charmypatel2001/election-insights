package com.election.insights.dto;

import lombok.Builder;

@Builder
public record CloseContestDto(
        Long constituencyId,
        String constituencyName,
        String state,
        String winnerName,
        String winnerParty,
        String winnerColor,
        String runnerUpName,
        String runnerUpParty,
        String runnerUpColor,
        long margin,
        double marginPct
) {}
