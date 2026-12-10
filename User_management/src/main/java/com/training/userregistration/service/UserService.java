package com.training.userregistration.service;

import com.training.userregistration.common.exception.DuplicateEmailException;
import com.training.userregistration.common.exception.ResourceNotFoundException;
import com.training.userregistration.dto.UpdateUserRequest;
import com.training.userregistration.dto.UserResponse;
import com.training.userregistration.model.User;
import com.training.userregistration.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserResponse getByEmail(String email) {
        return UserResponse.from(findByEmailOrThrow(email));
    }

    public UserResponse updateByEmail(String email, UpdateUserRequest request) {
        return applyUpdate(findByEmailOrThrow(email), request);
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .toList();
    }

    public UserResponse getUserById(String id, Authentication auth) {
        User target = findByIdOrThrow(id);
        ensureOwnerOrOrganizer(target, auth);
        return UserResponse.from(target);
    }

    public UserResponse updateUser(String id, UpdateUserRequest request, Authentication auth) {
        User target = findByIdOrThrow(id);
        ensureOwnerOrOrganizer(target, auth);
        return applyUpdate(target, request);
    }

    public void deleteUser(String id, Authentication auth) {
        User target = findByIdOrThrow(id);
        ensureOwnerOrOrganizer(target, auth);
        userRepository.delete(target);
    }

    private UserResponse applyUpdate(User user, UpdateUserRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailAndIdNot(normalizedEmail, user.getId())) {
            throw new DuplicateEmailException("That email is already used by another user");
        }

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(normalizedEmail);
        user.setMobileNumber(request.getMobileNumber().trim());

        return UserResponse.from(userRepository.save(user));
    }

    private User findByEmailOrThrow(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private User findByIdOrThrow(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private void ensureOwnerOrOrganizer(User target, Authentication auth) {
        boolean isOrganizer = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ORGANIZER".equals(a.getAuthority()));
        boolean isOwner = target.getEmail().equalsIgnoreCase(auth.getName());
        if (!isOrganizer && !isOwner) {
            throw new AccessDeniedException("You can only access or modify your own user profile");
        }
    }
}
