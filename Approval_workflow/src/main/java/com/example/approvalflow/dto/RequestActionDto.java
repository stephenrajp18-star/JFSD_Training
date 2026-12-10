package com.example.approvalflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequestActionDto(
        @NotBlank(message = "actorUserId is required")
        String actorUserId,

        @Size(max = 500, message = "Remarks cannot exceed 500 characters")
        String remarks
) {
}
