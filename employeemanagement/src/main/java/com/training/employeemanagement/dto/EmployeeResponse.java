package com.training.employeemanagement.dto;

import com.training.employeemanagement.model.Employee;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record EmployeeResponse(
        String id,
        String firstName,
        String lastName,
        String email,
        String mobileNumber,
        LocalDate dateOfBirth,
        String gender,
        String department,
        String designation,
        Double salary,
        LocalDate joiningDate,
        String employmentType,
        Integer experience,
        List<String> skills,
        String pinCode,
        String address,
        String createdBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(
                e.getId(),
                e.getFirstName(),
                e.getLastName(),
                e.getEmail(),
                e.getMobileNumber(),
                e.getDateOfBirth(),
                e.getGender(),
                e.getDepartment(),
                e.getDesignation(),
                e.getSalary(),
                e.getJoiningDate(),
                e.getEmploymentType(),
                e.getExperience(),
                e.getSkills(),
                e.getPinCode(),
                e.getAddress(),
                e.getCreatedBy(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }
}
