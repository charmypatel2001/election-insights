package com.election.insights.dto;

import lombok.Builder;

@Builder
public record ElectionSummaryDto(
        long totalSeats,
        long totalVotes,
        LeadingPartyDto leadingParty,
        double avgTurnoutPct
) {}
