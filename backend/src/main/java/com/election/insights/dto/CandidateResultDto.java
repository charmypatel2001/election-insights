package com.election.insights.dto;

import lombok.Builder;

@Builder
public record CandidateResultDto(
        String name,
        String party,
        String partyColor,
        long votes,
        double voteShare,
        boolean isWinner
) {}
