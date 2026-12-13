package com.training.employeemanagement;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.training.employeemanagement.dto.EmployeeRequest;
import com.training.employeemanagement.model.Employee;
import com.training.employeemanagement.repository.EmployeeRepository;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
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
class EmployeeManagementApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EmployeeRepository employeeRepository;

    @MockitoBean
    private MongoTemplate mongoTemplate;

    @Test
    void employeeCrudWithoutAuthentication() throws Exception {
        EmployeeRequest req = buildValidEmployeeRequest();
        Employee saved = new Employee(
                req.getFirstName(), req.getLastName(), req.getEmail(), req.getMobileNumber(),
                req.getDateOfBirth(), req.getGender(), req.getDepartment(), req.getDesignation(),
                req.getSalary(), req.getJoiningDate(), req.getEmploymentType(), req.getExperience(),
                req.getSkills(), req.getPinCode(), req.getAddress(), "system"
        );
        saved.setId("emp-1");

        when(employeeRepository.existsByEmail("john.dev@example.com")).thenReturn(false);
        when(employeeRepository.existsByMobileNumber("9988776655")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
            Employee e = inv.getArgument(0);
            if (e.getId() == null) {
                e.setId("emp-1");
            }
            return e;
        });
        when(employeeRepository.findAll()).thenReturn(List.of(saved));
        when(employeeRepository.findById("emp-1")).thenReturn(Optional.of(saved));

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value("emp-1"))
                .andExpect(jsonPath("$.data.department").value("IT"));

        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value("emp-1"));

        mockMvc.perform(get("/api/employees/emp-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("john.dev@example.com"));

        req.setDesignation("Senior Engineer");
        when(employeeRepository.existsByEmailAndIdNot("john.dev@example.com", "emp-1")).thenReturn(false);
        when(employeeRepository.existsByMobileNumberAndIdNot("9988776655", "emp-1")).thenReturn(false);

        mockMvc.perform(put("/api/employees/emp-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.designation").value("Senior Engineer"));

        mockMvc.perform(delete("/api/employees/emp-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(employeeRepository).delete(saved);
    }

    @Test
    void underageEmployeeRejected() throws Exception {
        EmployeeRequest underage = buildValidEmployeeRequest();
        underage.setDateOfBirth(LocalDate.now().minusYears(16));

        mockMvc.perform(post("/api/employees")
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
