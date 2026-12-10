package com.example.approvalflow.dto;

import com.example.approvalflow.enums.RequestCategory;
import com.example.approvalflow.enums.RequestPriority;
import com.example.approvalflow.enums.RequestStatus;
import com.example.approvalflow.model.ApprovalRequest;

import java.time.Instant;
import java.util.List;

public record RequestResponseDto(
        String id,
        String requestNo,
        String title,
        String description,
        RequestCategory category,
        RequestPriority priority,
        RequestStatus status,
        ApprovalRequest.UserSnapshot createdBy,
        ApprovalRequest.UserSnapshot assignedReviewer,
        Instant submittedAt,
        ApprovalRequest.SlaInfo sla,
        Instant escalatedAt,
        ApprovalRequest.Decision decision,
        Instant closedAt,
        boolean archived,
        Instant archivedAt,
        List<ApprovalRequest.HistoryEntry> history,
        Instant createdAt,
        Instant updatedAt,
        int version
) {
    public static RequestResponseDto from(ApprovalRequest r) {
        return new RequestResponseDto(
                r.getId(),
                r.getRequestNo(),
                r.getTitle(),
                r.getDescription(),
                r.getCategory(),
                r.getPriority(),
                r.getStatus(),
                r.getCreatedBy(),
                r.getAssignedReviewer(),
                r.getSubmittedAt(),
                r.getSla(),
                r.getEscalatedAt(),
                r.getDecision(),
                r.getClosedAt(),
                r.isArchived(),
                r.getArchivedAt(),
                r.getHistory(),
                r.getCreatedAt(),
                r.getUpdatedAt(),
                r.getVersion()
        );
    }
}
