package com.election.insights.dto;

import lombok.Builder;

@Builder
public record ElectionDto(Long id, int year, String type) {}
