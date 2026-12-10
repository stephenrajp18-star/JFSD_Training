package com.example.approvalflow.service;

import com.example.approvalflow.dto.CreateRequestDto;
import com.example.approvalflow.dto.RequestActionDto;
import com.example.approvalflow.dto.RequestDecisionDto;
import com.example.approvalflow.dto.RequestResponseDto;
import com.example.approvalflow.dto.SubmitRequestDto;
import com.example.approvalflow.enums.RequestStatus;
import com.example.approvalflow.enums.Role;
import com.example.approvalflow.exception.BadRequestException;
import com.example.approvalflow.exception.ConflictException;
import com.example.approvalflow.exception.ForbiddenOperationException;
import com.example.approvalflow.exception.ResourceNotFoundException;
import com.example.approvalflow.model.ApprovalRequest;
import com.example.approvalflow.model.ApprovalRequest.Decision;
import com.example.approvalflow.model.ApprovalRequest.DecisionActor;
import com.example.approvalflow.model.ApprovalRequest.HistoryEntry;
import com.example.approvalflow.model.ApprovalRequest.SlaInfo;
import com.example.approvalflow.model.ApprovalRequest.UserSnapshot;
import com.example.approvalflow.model.User;
import com.example.approvalflow.repository.RequestRepository;
import com.example.approvalflow.repository.UserRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class RequestService {

    private static final int DEFAULT_SLA_HOURS = 48;

    private final RequestRepository requestRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final RequestNumberService requestNumberService;
    private final MongoTemplate mongoTemplate;

    public RequestService(RequestRepository requestRepository,
                          UserRepository userRepository,
                          UserService userService,
                          RequestNumberService requestNumberService,
                          MongoTemplate mongoTemplate) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.requestNumberService = requestNumberService;
        this.mongoTemplate = mongoTemplate;
    }

    public RequestResponseDto create(CreateRequestDto dto) {
        User creator = userService.findActiveUserOrThrow(dto.createdByUserId(), "Creator");
        Instant now = Instant.now();

        for (int attempt = 0; attempt < 5; attempt++) {
            ApprovalRequest request = new ApprovalRequest();
            request.setRequestNo(requestNumberService.nextRequestNo());
            request.setTitle(dto.title().trim());
            request.setDescription(dto.description().trim());
            request.setCategory(dto.category());
            request.setPriority(dto.priority());
            request.setStatus(RequestStatus.DRAFT);
            request.setCreatedBy(new UserSnapshot(creator.getId(), creator.getName()));
            request.setArchived(false);
            request.setDeleted(false);
            request.setCreatedAt(now);
            request.setUpdatedAt(now);
            request.setVersion(0);
            request.getHistory().add(new HistoryEntry(
                    "CREATED",
                    null,
                    RequestStatus.DRAFT,
                    toActor(creator),
                    "Request created in DRAFT status",
                    now
            ));

            try {
                return RequestResponseDto.from(requestRepository.save(request));
            } catch (DuplicateKeyException ex) {
                requestNumberService.resyncFromDatabase();
            }
        }
        throw new ConflictException("Unable to allocate a unique request number; please retry");
    }

    public Page<RequestResponseDto> list(RequestStatus status, Pageable pageable) {
        Page<ApprovalRequest> page = status != null
                ? requestRepository.findByStatusAndDeletedFalse(status, pageable)
                : requestRepository.findByDeletedFalse(pageable);
        return page.map(RequestResponseDto::from);
    }

    public RequestResponseDto getById(String id) {
        return RequestResponseDto.from(findActiveRequestOrThrow(id));
    }

    public List<RequestResponseDto> getByUser(String userId) {
        userService.findUserOrThrow(userId);
        return requestRepository.findByCreatedByUserIdAndDeletedFalse(userId).stream()
                .map(RequestResponseDto::from)
                .toList();
    }

    public RequestResponseDto submit(String id, SubmitRequestDto dto) {
        ApprovalRequest request = findActiveRequestOrThrow(id);
        if (request.getStatus() != RequestStatus.DRAFT) {
            throw new BadRequestException("Only DRAFT requests can be submitted");
        }

        String actorId = (dto != null && dto.actorUserId() != null && !dto.actorUserId().isBlank())
                ? dto.actorUserId()
                : request.getCreatedBy().getUserId();
        User actor = userService.findActiveUserOrThrow(actorId, "Actor");
        ensureCreatorOrAdmin(request, actor);

        User reviewer = resolveReviewer(dto != null ? dto.reviewerUserId() : null);
        int slaHours = (dto != null && dto.slaHours() != null) ? dto.slaHours() : DEFAULT_SLA_HOURS;
        String remarks = (dto != null && dto.remarks() != null && !dto.remarks().isBlank())
                ? dto.remarks().trim()
                : "Submitted for review";

        Instant now = Instant.now();
        request.setStatus(RequestStatus.PENDING);
        request.setSubmittedAt(now);
        request.setAssignedReviewer(new UserSnapshot(reviewer.getId(), reviewer.getName()));
        request.setSla(new SlaInfo(now.plus(slaHours, ChronoUnit.HOURS), false, null));
        request.setUpdatedAt(now);
        request.setVersion(request.getVersion() + 1);
        request.getHistory().add(new HistoryEntry(
                "SUBMITTED",
                RequestStatus.DRAFT,
                RequestStatus.PENDING,
                toActor(actor),
                remarks,
                now
        ));

        ApprovalRequest saved = requestRepository.save(request);
        adjustActiveRequestCount(request.getCreatedBy().getUserId(), 1);
        return RequestResponseDto.from(saved);
    }

    public RequestResponseDto approve(String id, RequestDecisionDto dto) {
        return decide(id, dto, RequestStatus.APPROVED, "APPROVED");
    }

    public RequestResponseDto reject(String id, RequestDecisionDto dto) {
        if (dto.reason() == null || dto.reason().isBlank()) {
            throw new BadRequestException("Rejection reason is required");
        }
        return decide(id, dto, RequestStatus.REJECTED, "REJECTED");
    }

    public RequestResponseDto escalate(String id, RequestActionDto dto) {
        ApprovalRequest request = findActiveRequestOrThrow(id);
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new BadRequestException("Only PENDING requests can be escalated");
        }

        User actor = userService.findActiveUserOrThrow(dto.actorUserId(), "Actor");
        boolean slaBreached = request.getSla() != null
                && request.getSla().getDueAt() != null
                && Instant.now().isAfter(request.getSla().getDueAt());
        if (actor.getRole() == Role.USER && (!isCreator(request, actor) || !slaBreached)) {
            throw new ForbiddenOperationException("Only a REVIEWER, ADMIN, or creator after SLA breach can escalate");
        }

        Instant now = Instant.now();
        request.setStatus(RequestStatus.ESCALATED);
        request.setEscalatedAt(now);
        if (request.getSla() != null && !request.getSla().isBreached()) {
            request.getSla().setBreached(true);
            request.getSla().setBreachedAt(now);
        }
        request.setUpdatedAt(now);
        request.setVersion(request.getVersion() + 1);
        request.getHistory().add(new HistoryEntry(
                "ESCALATED",
                RequestStatus.PENDING,
                RequestStatus.ESCALATED,
                toActor(actor),
                blankToDefault(dto.remarks(), "Request escalated due to SLA/review priority"),
                now
        ));

        return RequestResponseDto.from(requestRepository.save(request));
    }

    public RequestResponseDto close(String id, RequestActionDto dto) {
        ApprovalRequest request = findActiveRequestOrThrow(id);
        if (request.getStatus() == RequestStatus.CLOSED) {
            throw new BadRequestException("Request is already CLOSED");
        }

        User actor = userService.findActiveUserOrThrow(dto.actorUserId(), "Actor");
        if (actor.getRole() == Role.USER && !isCreator(request, actor)) {
            throw new ForbiddenOperationException("You do not have permission to close this request");
        }

        RequestStatus previousStatus = request.getStatus();
        Instant now = Instant.now();
        request.setStatus(RequestStatus.CLOSED);
        request.setClosedAt(now);
        request.setUpdatedAt(now);
        request.setVersion(request.getVersion() + 1);
        request.getHistory().add(new HistoryEntry(
                "CLOSED",
                previousStatus,
                RequestStatus.CLOSED,
                toActor(actor),
                blankToDefault(dto.remarks(), "Request closed"),
                now
        ));

        ApprovalRequest saved = requestRepository.save(request);
        if (isActiveQueueStatus(previousStatus)) {
            adjustActiveRequestCount(request.getCreatedBy().getUserId(), -1);
        }
        return RequestResponseDto.from(saved);
    }

    public RequestResponseDto archive(String id, RequestActionDto dto) {
        ApprovalRequest request = findActiveRequestOrThrow(id);
        if (request.getStatus() == RequestStatus.PENDING || request.getStatus() == RequestStatus.ESCALATED) {
            throw new BadRequestException("Cannot archive an active PENDING or ESCALATED request");
        }
        if (request.isArchived()) {
            throw new BadRequestException("Request is already archived");
        }

        User actor = userService.findActiveUserOrThrow(dto.actorUserId(), "Actor");
        ensureCreatorOrAdmin(request, actor);

        Instant now = Instant.now();
        request.setArchived(true);
        request.setArchivedAt(now);
        request.setUpdatedAt(now);
        request.setVersion(request.getVersion() + 1);
        request.getHistory().add(new HistoryEntry(
                "ARCHIVED",
                request.getStatus(),
                request.getStatus(),
                toActor(actor),
                blankToDefault(dto.remarks(), "Request archived"),
                now
        ));

        return RequestResponseDto.from(requestRepository.save(request));
    }

    public void softDelete(String id, String actorUserId, String remarks) {
        ApprovalRequest request = findActiveRequestOrThrow(id);
        User actor = userService.findActiveUserOrThrow(actorUserId, "Actor");
        ensureCreatorOrAdmin(request, actor);

        RequestStatus previousStatus = request.getStatus();
        Instant now = Instant.now();
        request.setDeleted(true);
        request.setDeletedAt(now);
        request.setUpdatedAt(now);
        request.setVersion(request.getVersion() + 1);
        request.getHistory().add(new HistoryEntry(
                "DELETED",
                previousStatus,
                previousStatus,
                toActor(actor),
                blankToDefault(remarks, "Request soft-deleted"),
                now
        ));

        requestRepository.save(request);
        if (isActiveQueueStatus(previousStatus)) {
            adjustActiveRequestCount(request.getCreatedBy().getUserId(), -1);
        }
    }

    private RequestResponseDto decide(String id, RequestDecisionDto dto, RequestStatus targetStatus, String action) {
        ApprovalRequest request = findActiveRequestOrThrow(id);
        if (!isActiveQueueStatus(request.getStatus())) {
            throw new BadRequestException("Only PENDING or ESCALATED requests can be " + action.toLowerCase());
        }

        User reviewer = userService.findActiveUserOrThrow(dto.reviewerUserId(), "Reviewer");
        if (reviewer.getRole() != Role.REVIEWER && reviewer.getRole() != Role.ADMIN) {
            throw new ForbiddenOperationException("Only an active REVIEWER or ADMIN can " + action.toLowerCase() + " a request");
        }
        if (reviewer.getRole() == Role.REVIEWER && isCreator(request, reviewer)) {
            throw new ForbiddenOperationException("A reviewer cannot approve or reject their own request");
        }

        RequestStatus previousStatus = request.getStatus();
        Instant now = Instant.now();
        DecisionActor actor = toActor(reviewer);
        String reason = blankToDefault(dto.reason(), action.equals("APPROVED") ? "Approved" : "Rejected");

        if (request.getSla() != null && request.getSla().getDueAt() != null
                && now.isAfter(request.getSla().getDueAt()) && !request.getSla().isBreached()) {
            request.getSla().setBreached(true);
            request.getSla().setBreachedAt(now);
        }

        request.setStatus(targetStatus);
        request.setAssignedReviewer(new UserSnapshot(reviewer.getId(), reviewer.getName()));
        request.setDecision(new Decision(action, actor, reason, now));
        request.setUpdatedAt(now);
        request.setVersion(request.getVersion() + 1);
        request.getHistory().add(new HistoryEntry(
                action,
                previousStatus,
                targetStatus,
                actor,
                reason,
                now
        ));

        ApprovalRequest saved = requestRepository.save(request);
        adjustActiveRequestCount(request.getCreatedBy().getUserId(), -1);
        return RequestResponseDto.from(saved);
    }

    private User resolveReviewer(String reviewerUserId) {
        if (reviewerUserId != null && !reviewerUserId.isBlank()) {
            User reviewer = userService.findActiveUserOrThrow(reviewerUserId, "Assigned reviewer");
            if (reviewer.getRole() != Role.REVIEWER && reviewer.getRole() != Role.ADMIN) {
                throw new BadRequestException("Assigned reviewer must have REVIEWER or ADMIN role");
            }
            return reviewer;
        }
        List<User> reviewers = userRepository.findByRoleAndActiveTrue(Role.REVIEWER);
        if (!reviewers.isEmpty()) {
            return reviewers.get(0);
        }
        List<User> admins = userRepository.findByRoleAndActiveTrue(Role.ADMIN);
        if (!admins.isEmpty()) {
            return admins.get(0);
        }
        throw new BadRequestException("No active REVIEWER or ADMIN is available for assignment");
    }

    private ApprovalRequest findActiveRequestOrThrow(String id) {
        return requestRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found with id: " + id));
    }

    private void adjustActiveRequestCount(String userId, int delta) {
        if (delta > 0) {
            Query query = Query.query(Criteria.where("_id").is(userId));
            mongoTemplate.updateFirst(query, new Update().inc("activeRequestCount", delta), User.class);
        } else if (delta < 0) {
            Query query = Query.query(Criteria.where("_id").is(userId).and("activeRequestCount").gt(0));
            mongoTemplate.updateFirst(query, new Update().inc("activeRequestCount", delta), User.class);
        }
    }

    private boolean isActiveQueueStatus(RequestStatus status) {
        return status == RequestStatus.PENDING || status == RequestStatus.ESCALATED;
    }

    private boolean isCreator(ApprovalRequest request, User user) {
        return request.getCreatedBy() != null && user.getId().equals(request.getCreatedBy().getUserId());
    }

    private void ensureCreatorOrAdmin(ApprovalRequest request, User actor) {
        if (actor.getRole() != Role.ADMIN && !isCreator(request, actor)) {
            throw new ForbiddenOperationException("Only the request creator or an ADMIN can perform this action");
        }
    }

    private DecisionActor toActor(User user) {
        return new DecisionActor(user.getId(), user.getName(), user.getRole().name());
    }

    private String blankToDefault(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
