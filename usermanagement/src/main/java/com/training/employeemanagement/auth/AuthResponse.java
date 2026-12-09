package com.training.employeemanagement.auth;

import com.training.employeemanagement.user.Role;

public record AuthResponse(String token, Integer userId, String name, String email, Role role) {}
