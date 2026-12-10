package com.training.userregistration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.training.userregistration.dto.LoginRequest;
import com.training.userregistration.dto.RegisterRequest;
import com.training.userregistration.model.Role;
import com.training.userregistration.model.User;
import com.training.userregistration.repository.UserRepository;
import com.training.userregistration.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@EnableAutoConfiguration(exclude = {
        MongoAutoConfiguration.class,
        MongoDataAutoConfiguration.class,
        MongoRepositoriesAutoConfiguration.class
})
@TestPropertySource(properties = {
        "jwt.secret=test-jwt-secret-key-at-least-32-characters-long"
})
class UserRegistrationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private MongoTemplate mongoTemplate;

    private User normalUser;
    private User organizerUser;
    private String userToken;
    private String organizerToken;

    @BeforeEach
    void setUp() {
        normalUser = new User("Alice", "Smith", "alice@example.com",
                passwordEncoder.encode("Password123"), "9876543210", Role.USER);
        normalUser.setId("user-1");

        organizerUser = new User("Bob", "Boss", "bob@example.com",
                passwordEncoder.encode("Password123"), "9876543211", Role.ORGANIZER);
        organizerUser.setId("org-1");

        userToken = jwtService.generateToken(normalUser);
        organizerToken = jwtService.generateToken(organizerUser);

        when(userRepository.findByEmail("alice@example.com")).thenReturn(Optional.of(normalUser));
        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(organizerUser));
        when(userRepository.findById("user-1")).thenReturn(Optional.of(normalUser));
        when(userRepository.findById("org-1")).thenReturn(Optional.of(organizerUser));
    }

    @Test
    void registerAndLoginFlow() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setFirstName("Jane");
        req.setLastName("Doe");
        req.setEmail("jane@example.com");
        req.setPassword("Secret1234");
        req.setMobileNumber("9123456789");
        req.setRole(Role.USER);

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId("user-2");
            return u;
        });

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.email").value("jane@example.com"))
                .andExpect(jsonPath("$.data.role").value("USER"));

        LoginRequest login = new LoginRequest();
        login.setEmail("alice@example.com");
        login.setPassword("Password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void roleAndOwnershipEnforced() throws Exception {
        when(userRepository.findAll()).thenReturn(List.of(normalUser, organizerUser));

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("alice@example.com"));

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users/org-1")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2));
    }
}
