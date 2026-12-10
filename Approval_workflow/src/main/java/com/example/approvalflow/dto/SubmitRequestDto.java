package com.example.approvalflow.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record SubmitRequestDto(
        String actorUserId,
        String reviewerUserId,
        @Min(value = 1, message = "SLA hours must be at least 1")
        Integer slaHours,
        @Size(max = 500, message = "Remarks cannot exceed 500 characters")
        String remarks
) {
}
