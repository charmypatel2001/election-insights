package com.election.insights.dto;

import lombok.Builder;

@Builder
public record PartyTallyDto(
        String partyAbbr,
        String partyName,
        String colorHex,
        long seats,
        double voteShare
) {}
