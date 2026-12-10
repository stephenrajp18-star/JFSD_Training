package com.training.userregistration.controller;

import com.training.userregistration.common.ApiResponse;
import com.training.userregistration.dto.UpdateUserRequest;
import com.training.userregistration.dto.UserResponse;
import com.training.userregistration.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me(Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Profile fetched successfully", userService.getByEmail(auth.getName())));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateMe(@Valid @RequestBody UpdateUserRequest request,
                                                              Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated successfully", userService.updateByEmail(auth.getName(), request)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok("Users fetched successfully", userService.getAllUsers()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getById(@PathVariable String id, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("User fetched successfully", userService.getUserById(id, auth)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> update(@PathVariable String id,
                                                            @Valid @RequestBody UpdateUserRequest request,
                                                            Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("User updated successfully", userService.updateUser(id, request, auth)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable String id, Authentication auth) {
        userService.deleteUser(id, auth);
        return ResponseEntity.ok(ApiResponse.ok("User deleted successfully", null));
    }
}
