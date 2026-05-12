package com.election.insights.dto;

import lombok.Builder;
import java.util.List;

@Builder
public record IngestResultDto(
        int rowsProcessed,
        int partiesCreated,
        int statesCreated,
        int constituenciesCreated,
        int candidatesCreated,
        List<IngestError> errors
) {
    @Builder
    public record IngestError(int row, String message) {}
}
