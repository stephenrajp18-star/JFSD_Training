package com.training.employeemanagement.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    public record UserResponse(Integer id, String name, String email, Role role) {
        static UserResponse from(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole());
        }
    }

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** Any logged-in user: own profile. */
    @GetMapping("/me")
    public UserResponse me(Authentication auth) {
        return userRepository.findByEmail(auth.getName())
                .map(UserResponse::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    /** ORGANIZER only: list all users. */
    @GetMapping
    @PreAuthorize("hasRole('ORGANIZER')")
    public List<UserResponse> all() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }
}
