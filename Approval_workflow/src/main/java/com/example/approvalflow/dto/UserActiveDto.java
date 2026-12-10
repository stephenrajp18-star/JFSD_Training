package com.example.approvalflow.dto;

import jakarta.validation.constraints.NotNull;

public record UserActiveDto(
        @NotNull(message = "Active flag is required")
        Boolean active
) {
}
