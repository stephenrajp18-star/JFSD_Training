package com.training.management;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.training.management.employee.Employee;
import com.training.management.employee.EmployeeRepository;
import com.training.management.employee.EmployeeService;
import com.training.management.employee.dto.EmployeeRequest;
import com.training.management.security.JwtService;
import com.training.management.user.AuthService;
import com.training.management.user.Role;
import com.training.management.user.User;
import com.training.management.user.UserRepository;
import com.training.management.user.UserService;
import com.training.management.user.dto.LoginRequest;
import com.training.management.user.dto.RegisterRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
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
@TestPropertySource(properties = {
        "jwt.secret=test-jwt-secret-key-at-least-32-characters-long"
})
class ManagementApiTest {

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
    private EmployeeRepository employeeRepository;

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
    void registerUserSuccess() throws Exception {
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
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void loginSuccessAndInvalidCredentialsRejected() throws Exception {
        LoginRequest valid = new LoginRequest();
        valid.setEmail("alice@example.com");
        valid.setPassword("Password123");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("USER"));

        LoginRequest invalid = new LoginRequest();
        invalid.setEmail("alice@example.com");
        invalid.setPassword("WrongPass");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedAndInvalidJwtRejected() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/employees")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleBasedAccessControlOnUsersAndEmployees() throws Exception {
        when(userRepository.findAll()).thenReturn(List.of(normalUser, organizerUser));

        // USER can view own profile, cannot list all users or access another user
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"));

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/users/org-1")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // ORGANIZER can list all users
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + organizerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void employeeCrudAndRoleEnforcement() throws Exception {
        EmployeeRequest req = buildValidEmployeeRequest();

        // USER cannot create employee
        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // ORGANIZER can create employee
        when(employeeRepository.existsByEmail("john.dev@example.com")).thenReturn(false);
        when(employeeRepository.existsByMobileNumber("9988776655")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
            Employee e = inv.getArgument(0);
            e.setId("emp-1");
            return e;
        });

        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("emp-1"))
                .andExpect(jsonPath("$.department").value("IT"))
                .andExpect(jsonPath("$.createdBy").value("bob@example.com"));
    }

    @Test
    void underageEmployeeRejected() throws Exception {
        EmployeeRequest underage = buildValidEmployeeRequest();
        underage.setDateOfBirth(LocalDate.now().minusYears(16));

        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + organizerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(underage)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Employee must be at least 18 years old"));
    }

    private EmployeeRequest buildValidEmployeeRequest() {
        EmployeeRequest req = new EmployeeRequest();
        req.setFirstName("John");
        req.setLastName("Developer");
        req.setEmail("john.dev@example.com");
        req.setMobileNumber("9988776655");
        req.setDateOfBirth(LocalDate.of(1998, 5, 15));
        req.setGender("MALE");
        req.setDepartment("IT");
        req.setDesignation("Software Engineer");
        req.setSalary(65000.0);
        req.setJoiningDate(LocalDate.now().plusDays(5));
        req.setEmploymentType("FULL_TIME");
        req.setExperience(3);
        req.setSkills(List.of("Java", "Spring Boot", "MongoDB"));
        req.setPinCode("600001");
        req.setAddress("123 Anna Salai, Chennai, Tamil Nadu");
        return req;
    }
}
