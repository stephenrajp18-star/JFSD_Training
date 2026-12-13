package com.training.userregistration.service;

import com.training.userregistration.common.exception.DuplicateEmailException;
import com.training.userregistration.common.exception.ResourceNotFoundException;
import com.training.userregistration.dto.RegisterRequest;
import com.training.userregistration.dto.UpdateUserRequest;
import com.training.userregistration.dto.UserResponse;
import com.training.userregistration.model.Role;
import com.training.userregistration.model.User;
import com.training.userregistration.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse createUser(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("An account with this email already exists");
        }

        Role assignedRole = request.getRole() != null ? request.getRole() : Role.USER;
        User user = new User(
                request.getFirstName().trim(),
                request.getLastName().trim(),
                email,
                passwordEncoder.encode(request.getPassword()),
                request.getMobileNumber().trim(),
                assignedRole
        );

        return UserResponse.from(userRepository.save(user));
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    public UserResponse getUserById(String id) {
        return UserResponse.from(findByIdOrThrow(id));
    }

    public UserResponse updateUser(String id, UpdateUserRequest request) {
        User user = findByIdOrThrow(id);
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailAndIdNot(normalizedEmail, user.getId())) {
            throw new DuplicateEmailException("That email is already used by another user");
        }

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(normalizedEmail);
        user.setMobileNumber(request.getMobileNumber().trim());

        return UserResponse.from(userRepository.save(user));
    }

    public void deleteUser(String id) {
        User target = findByIdOrThrow(id);
        userRepository.delete(target);
    }

    private User findByIdOrThrow(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
