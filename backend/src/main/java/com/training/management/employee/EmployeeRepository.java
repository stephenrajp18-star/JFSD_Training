package com.training.management.employee;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface EmployeeRepository extends MongoRepository<Employee, String> {
    boolean existsByEmail(String email);
    boolean existsByMobileNumber(String mobileNumber);
    boolean existsByEmailAndIdNot(String email, String id);
    boolean existsByMobileNumberAndIdNot(String mobileNumber, String id);
    List<Employee> findByDepartment(String department);
    List<Employee> findByEmploymentType(String employmentType);
}
