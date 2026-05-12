package com.election.insights.dto;

import lombok.Builder;

@Builder
public record StateDto(Long id, String name, String code) {}
