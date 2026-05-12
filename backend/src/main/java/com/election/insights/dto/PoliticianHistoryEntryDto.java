package com.election.insights.dto;

import lombok.Builder;

@Builder
public record PoliticianHistoryEntryDto(
        Long electionId,
        int  year,
        String electionType,
        Long   constituencyId,
        String constituencyName,
        String state,
        long   voteCount,
        boolean winner,
        long   margin,
        double voteSharePct
) {}
