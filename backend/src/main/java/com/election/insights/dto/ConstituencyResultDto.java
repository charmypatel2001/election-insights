package com.election.insights.dto;

import lombok.Builder;
import java.util.List;

@Builder
public record ConstituencyResultDto(
        Long constituencyId,
        String name,
        String state,
        long totalVotes,
        double turnoutPct,
        List<CandidateResultDto> candidates
) {}
