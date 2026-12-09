package com.training.management.dto;

import com.training.management.model.Role;
import com.training.management.model.User;

import java.time.Instant;

public record UserResponse(
        String id,
        String firstName,
        String lastName,
        String email,
        String mobileNumber,
        Role role,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getMobileNumber(),
                user.getRole(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
