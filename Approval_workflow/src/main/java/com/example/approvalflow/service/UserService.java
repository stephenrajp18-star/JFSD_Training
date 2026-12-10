package com.example.approvalflow.service;

import com.example.approvalflow.dto.CreateUserDto;
import com.example.approvalflow.dto.UserResponseDto;
import com.example.approvalflow.enums.Role;
import com.example.approvalflow.exception.BadRequestException;
import com.example.approvalflow.exception.ConflictException;
import com.example.approvalflow.exception.ResourceNotFoundException;
import com.example.approvalflow.model.User;
import com.example.approvalflow.repository.UserRepository;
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

    public List<UserResponseDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponseDto::from)
                .toList();
    }

    public UserResponseDto getUserById(String id) {
        return UserResponseDto.from(findUserOrThrow(id));
    }

    public UserResponseDto createUser(CreateUserDto dto) {
        String normalizedEmail = dto.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }
        Role assignedRole = dto.role() != null ? dto.role() : Role.USER;
        User user = new User(
                dto.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(dto.password()),
                assignedRole,
                true
        );
        return UserResponseDto.from(userRepository.save(user));
    }

    public UserResponseDto updateActiveStatus(String id, boolean active) {
        User user = findUserOrThrow(id);
        user.setActive(active);
        user.setVersion(user.getVersion() + 1);
        return UserResponseDto.from(userRepository.save(user));
    }

    public User findUserOrThrow(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    public User findActiveUserOrThrow(String id, String label) {
        User user = findUserOrThrow(id);
        if (!user.isActive()) {
            throw new BadRequestException(label + " is inactive");
        }
        return user;
    }
}
