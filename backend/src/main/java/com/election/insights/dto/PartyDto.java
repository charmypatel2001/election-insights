package com.election.insights.dto;

import lombok.Builder;

@Builder
public record PartyDto(Long id, String abbr, String name, String colorHex) {}
