package com.training.employeemanagement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.training.employeemanagement.dto.EmployeeRequest;
import com.training.employeemanagement.model.Employee;
import com.training.employeemanagement.repository.EmployeeRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration;
import org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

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
class EmployeeManagementApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @MockitoBean
    private EmployeeRepository employeeRepository;

    @MockitoBean
    private MongoTemplate mongoTemplate;

    private String userToken;
    private String organizerToken;

    @BeforeEach
    void setUp() {
        userToken = createToken("alice@example.com", "USER");
        organizerToken = createToken("bob@example.com", "ORGANIZER");
    }

    @Test
    void employeeCrudAndRoleEnforcement() throws Exception {
        EmployeeRequest req = buildValidEmployeeRequest();

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/employees")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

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
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("emp-1"))
                .andExpect(jsonPath("$.data.department").value("IT"))
                .andExpect(jsonPath("$.data.createdBy").value("bob@example.com"));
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

    private String createToken(String email, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + 3600_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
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
