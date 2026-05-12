package com.election.insights.dto;

import lombok.Builder;

@Builder
public record LeadingPartyDto(String abbr, long seats, String colorHex) {}
