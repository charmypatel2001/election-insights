package com.election.insights.dto;

import lombok.Builder;
import java.util.List;

@Builder
public record PoliticianProfileDto(
        String name,
        String partyAbbr,
        String partyName,
        String partyColor,
        int    totalElections,
        int    wins,
        long   totalVotes,
        String latestConstituency,
        String latestState,
        List<PoliticianHistoryEntryDto> history
) {}
