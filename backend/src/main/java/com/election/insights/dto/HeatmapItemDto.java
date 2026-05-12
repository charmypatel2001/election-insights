package com.election.insights.dto;

import lombok.Builder;

@Builder
public record HeatmapItemDto(
        Long constituencyId,
        String constituencyName,
        String state,
        String winnerParty,
        String winnerColor,
        double marginPct
) {}
