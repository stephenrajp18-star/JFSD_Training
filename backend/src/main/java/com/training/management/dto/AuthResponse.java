package com.training.management.dto;

import com.training.management.model.Role;

public record AuthResponse(
        String token,
        String id,
        String firstName,
        String lastName,
        String email,
        String mobileNumber,
        Role role
) {
}
