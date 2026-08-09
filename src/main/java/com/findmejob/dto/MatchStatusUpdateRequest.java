package com.findmejob.dto;

import com.findmejob.entity.MatchStatus;
import jakarta.validation.constraints.NotNull;

public record MatchStatusUpdateRequest(
        @NotNull(message = "Status is required") MatchStatus status
) {
}
