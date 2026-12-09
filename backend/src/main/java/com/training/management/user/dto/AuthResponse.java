package com.training.management.user.dto;

import com.training.management.user.Role;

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
