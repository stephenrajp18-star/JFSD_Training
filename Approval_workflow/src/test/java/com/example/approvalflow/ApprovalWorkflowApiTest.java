package com.example.approvalflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.approvalflow.dto.CreateRequestDto;
import com.example.approvalflow.dto.RequestActionDto;
import com.example.approvalflow.dto.RequestDecisionDto;
import com.example.approvalflow.dto.SubmitRequestDto;
import com.example.approvalflow.enums.RequestCategory;
import com.example.approvalflow.enums.RequestPriority;
import com.example.approvalflow.enums.RequestStatus;
import com.example.approvalflow.enums.Role;
import com.example.approvalflow.model.ApprovalRequest;
import com.example.approvalflow.model.User;
import com.example.approvalflow.repository.RequestRepository;
import com.example.approvalflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnableAutoConfiguration(exclude = {
        MongoAutoConfiguration.class,
        MongoDataAutoConfiguration.class,
        MongoRepositoriesAutoConfiguration.class
})
class ApprovalWorkflowApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RequestRepository requestRepository;

    @MockitoBean
    private MongoTemplate mongoTemplate;

    private User activeUser;
    private User inactiveUser;
    private User reviewer;

    @BeforeEach
    void setUp() {
        activeUser = new User("Asha Nair", "asha@approvalflow.test", "$2a$10$secretHash", Role.USER, true);
        activeUser.setId("6744b0a1f1a2b3c4d5e6f004");

        inactiveUser = new User("Inactive User", "inactive@approvalflow.test", "$2a$10$secretHash", Role.USER, false);
        inactiveUser.setId("6744b0a1f1a2b3c4d5e6f009");

        reviewer = new User("Ravi Kumar", "ravi@approvalflow.test", "$2a$10$secretHash", Role.REVIEWER, true);
        reviewer.setId("6744b0a1f1a2b3c4d5e6f002");

        when(userRepository.findById("6744b0a1f1a2b3c4d5e6f004")).thenReturn(Optional.of(activeUser));
        when(userRepository.findById("6744b0a1f1a2b3c4d5e6f009")).thenReturn(Optional.of(inactiveUser));
        when(userRepository.findById("6744b0a1f1a2b3c4d5e6f002")).thenReturn(Optional.of(reviewer));
        when(userRepository.findByRoleAndActiveTrue(Role.REVIEWER)).thenReturn(List.of(reviewer));
        when(userRepository.findAll()).thenReturn(List.of(activeUser, reviewer));
    }

    @Test
    void listUsersNeverExposesPasswordHash() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("secretHash"))));
    }

    @Test
    void createDraftRejectsUnknownAndInactiveCreator() throws Exception {
        CreateRequestDto unknownDto = new CreateRequestDto(
                "New monitor", "A 27-inch monitor", RequestCategory.IT, RequestPriority.MEDIUM, "unknown-id");
        when(userRepository.findById("unknown-id")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unknownDto)))
                .andExpect(status().isNotFound());

        CreateRequestDto inactiveDto = new CreateRequestDto(
                "New monitor", "A 27-inch monitor", RequestCategory.IT, RequestPriority.MEDIUM, inactiveUser.getId());

        mockMvc.perform(post("/api/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inactiveDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Creator is inactive"));
    }

    @Test
    void fullWorkflowCreateSubmitAndApproveAndNegativeGuards() throws Exception {
        when(requestRepository.findTopByRequestNoStartingWithOrderByRequestNoDesc(anyString()))
                .thenReturn(Optional.empty());
        when(requestRepository.save(any(ApprovalRequest.class))).thenAnswer(inv -> {
            ApprovalRequest r = inv.getArgument(0);
            if (r.getId() == null) {
                r.setId("6744c0a1f1a2b3c4d5e6f799");
            }
            return r;
        });

        // 1. Create DRAFT
        CreateRequestDto createDto = new CreateRequestDto(
                "New monitor for design team",
                "A 27-inch monitor for the design workstation.",
                RequestCategory.IT,
                RequestPriority.MEDIUM,
                activeUser.getId()
        );
        mockMvc.perform(post("/api/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("DRAFT"));

        // Prepare stored DRAFT for submit & negative approve test
        ApprovalRequest draft = new ApprovalRequest();
        draft.setId("6744c0a1f1a2b3c4d5e6f799");
        draft.setRequestNo("REQ-2026-000001");
        draft.setTitle(createDto.title());
        draft.setDescription(createDto.description());
        draft.setCategory(createDto.category());
        draft.setPriority(createDto.priority());
        draft.setStatus(RequestStatus.DRAFT);
        draft.setCreatedBy(new ApprovalRequest.UserSnapshot(activeUser.getId(), activeUser.getName()));
        when(requestRepository.findByIdAndDeletedFalse(draft.getId())).thenReturn(Optional.of(draft));

        // 2. Approving a DRAFT fails (400)
        mockMvc.perform(post("/api/requests/" + draft.getId() + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestDecisionDto(reviewer.getId(), "OK"))))
                .andExpect(status().isBadRequest());

        // 3. Submit DRAFT -> PENDING
        mockMvc.perform(post("/api/requests/" + draft.getId() + "/submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitRequestDto(activeUser.getId(), reviewer.getId(), 24, "Please review"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.assignedReviewer.name").value("Ravi Kumar"));

        // 4. Non-reviewer USER attempting approval gets 403 Forbidden
        mockMvc.perform(post("/api/requests/" + draft.getId() + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestDecisionDto(activeUser.getId(), "Self approve"))))
                .andExpect(status().isForbidden());

        // 5. Reject without reason fails (400)
        mockMvc.perform(post("/api/requests/" + draft.getId() + "/reject")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestDecisionDto(reviewer.getId(), ""))))
                .andExpect(status().isBadRequest());

        // 6. Reviewer approves PENDING -> APPROVED
        mockMvc.perform(post("/api/requests/" + draft.getId() + "/approve")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestDecisionDto(reviewer.getId(), "Approved for design team"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.decision.outcome").value("APPROVED"));

        // 7. Close & list non-deleted
        mockMvc.perform(post("/api/requests/" + draft.getId() + "/close")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RequestActionDto(activeUser.getId(), "Received hardware"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));

        when(requestRepository.findByDeletedFalse(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(draft)));
        mockMvc.perform(get("/api/requests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }
}
