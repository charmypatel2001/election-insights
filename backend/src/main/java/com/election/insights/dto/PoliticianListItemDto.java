package com.election.insights.dto;

import lombok.Builder;

@Builder
public record PoliticianListItemDto(
        String name,
        String partyAbbr,
        String partyName,
        String partyColor,
        int    totalElections,
        int    wins,
        long   totalVotes,
        String latestConstituency,
        String latestState
) {}
