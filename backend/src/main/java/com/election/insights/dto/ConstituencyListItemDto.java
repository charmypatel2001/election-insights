package com.election.insights.dto;

import lombok.Builder;

@Builder
public record ConstituencyListItemDto(
        Long id,
        String name,
        String state,
        String winnerName,
        String winnerParty,
        String partyColor,
        long totalVotes,
        long margin
) {}
