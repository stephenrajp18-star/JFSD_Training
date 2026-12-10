package com.training.userregistration.dto;

import com.training.userregistration.model.Role;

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
