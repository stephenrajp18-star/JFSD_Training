package com.training.employeemanagement.service;

import com.training.employeemanagement.common.exception.DuplicateEmployeeException;
import com.training.employeemanagement.common.exception.ResourceNotFoundException;
import com.training.employeemanagement.dto.EmployeeRequest;
import com.training.employeemanagement.dto.EmployeeResponse;
import com.training.employeemanagement.model.Employee;
import com.training.employeemanagement.repository.EmployeeRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class EmployeeService {

    private static final Set<String> DEPARTMENTS = Set.of("IT", "HR", "FINANCE", "MARKETING", "SALES", "OPERATIONS");
    private static final Set<String> GENDERS = Set.of("MALE", "FEMALE", "OTHER");
    private static final Set<String> TYPES = Set.of("FULL_TIME", "PART_TIME", "CONTRACT");

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public EmployeeResponse createEmployee(EmployeeRequest request, String createdByEmail) {
        validateBusinessRules(request);
        checkDuplicates(request, null);

        List<String> cleanedSkills = request.getSkills().stream()
                .map(String::trim)
                .toList();

        Employee employee = new Employee(
                request.getFirstName().trim(),
                request.getLastName().trim(),
                normalize(request.getEmail()),
                request.getMobileNumber().trim(),
                request.getDateOfBirth(),
                upper(request.getGender()),
                upper(request.getDepartment()),
                request.getDesignation().trim(),
                request.getSalary(),
                request.getJoiningDate(),
                upper(request.getEmploymentType()),
                request.getExperience(),
                cleanedSkills,
                request.getPinCode().trim(),
                request.getAddress().trim(),
                createdByEmail
        );

        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findAll().stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    public EmployeeResponse getEmployeeById(String id) {
        return EmployeeResponse.from(findEmployeeOrThrow(id));
    }

    public EmployeeResponse updateEmployee(String id, EmployeeRequest request) {
        Employee employee = findEmployeeOrThrow(id);
        validateBusinessRules(request);
        checkDuplicates(request, id);

        employee.setFirstName(request.getFirstName().trim());
        employee.setLastName(request.getLastName().trim());
        employee.setEmail(normalize(request.getEmail()));
        employee.setMobileNumber(request.getMobileNumber().trim());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(upper(request.getGender()));
        employee.setDepartment(upper(request.getDepartment()));
        employee.setDesignation(request.getDesignation().trim());
        employee.setSalary(request.getSalary());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setEmploymentType(upper(request.getEmploymentType()));
        employee.setExperience(request.getExperience());
        employee.setSkills(request.getSkills().stream().map(String::trim).toList());
        employee.setPinCode(request.getPinCode().trim());
        employee.setAddress(request.getAddress().trim());

        return EmployeeResponse.from(employeeRepository.save(employee));
    }

    public void deleteEmployee(String id) {
        Employee employee = findEmployeeOrThrow(id);
        employeeRepository.delete(employee);
    }

    public List<EmployeeResponse> getByDepartment(String department) {
        String normalizedDept = upper(department);
        if (!DEPARTMENTS.contains(normalizedDept)) {
            throw new IllegalArgumentException("Invalid department. Allowed: " + DEPARTMENTS);
        }
        return employeeRepository.findByDepartment(normalizedDept).stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    public List<EmployeeResponse> getByType(String type) {
        String normalizedType = upper(type);
        if (!TYPES.contains(normalizedType)) {
            throw new IllegalArgumentException("Employment type must be FULL_TIME, PART_TIME or CONTRACT");
        }
        return employeeRepository.findByEmploymentType(normalizedType).stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    private Employee findEmployeeOrThrow(String id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + id));
    }

    private void validateBusinessRules(EmployeeRequest r) {
        if (!GENDERS.contains(upper(r.getGender()))) {
            throw new IllegalArgumentException("Gender must be MALE, FEMALE or OTHER");
        }
        if (!DEPARTMENTS.contains(upper(r.getDepartment()))) {
            throw new IllegalArgumentException("Invalid department. Allowed: " + DEPARTMENTS);
        }
        if (!TYPES.contains(upper(r.getEmploymentType()))) {
            throw new IllegalArgumentException("Employment type must be FULL_TIME, PART_TIME or CONTRACT");
        }
        int age = Period.between(r.getDateOfBirth(), LocalDate.now()).getYears();
        if (age < 18) {
            throw new IllegalArgumentException("Employee must be at least 18 years old");
        }
    }

    private void checkDuplicates(EmployeeRequest r, String currentId) {
        String email = normalize(r.getEmail());
        String mobile = r.getMobileNumber().trim();

        boolean emailExists = currentId == null
                ? employeeRepository.existsByEmail(email)
                : employeeRepository.existsByEmailAndIdNot(email, currentId);
        if (emailExists) {
            throw new DuplicateEmployeeException("Email is already registered");
        }

        boolean mobileExists = currentId == null
                ? employeeRepository.existsByMobileNumber(mobile)
                : employeeRepository.existsByMobileNumberAndIdNot(mobile, currentId);
        if (mobileExists) {
            throw new DuplicateEmployeeException("Mobile number is already registered");
        }
    }

    private String normalize(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private String upper(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }
}
