package com.training.management.user.dto;

import com.training.management.user.Role;
import com.training.management.user.User;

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
