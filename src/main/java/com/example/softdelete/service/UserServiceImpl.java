package com.example.softdelete.service;

import com.example.softdelete.dto.UserRequest;
import com.example.softdelete.dto.UserResponse;
import com.example.softdelete.entity.User;
import com.example.softdelete.exception.ResourceNotFoundException;
import com.example.softdelete.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    @Transactional
    public UserResponse createUser(UserRequest request) {
        log.info("Creating user with email: {}", request.getEmail());
        User user = User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .department(request.getDepartment())
            .role(request.getRole())
            .build();
        return mapToResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        log.info("Fetching all active users");
        // @SQLRestriction automatically filters out soft-deleted records
        return userRepository.findAll().stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        log.info("Fetching active user with id: {}", id);
        // findById is filtered by @SQLRestriction — returns empty if soft-deleted
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return mapToResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UserRequest request) {
        log.info("Updating user with id: {}", id);
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setDepartment(request.getDepartment());
        user.setRole(request.getRole());
        return mapToResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void softDeleteUser(Long id) {
        log.info("Soft-deleting user with id: {}", id);
        User user = userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        // Triggers @SQLDelete: UPDATE users SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?
        userRepository.delete(user);
        log.info("User {} soft-deleted successfully (record preserved in DB)", id);
    }

    @Override
    @Transactional
    public UserResponse restoreUser(Long id) {
        log.info("Restoring soft-deleted user with id: {}", id);
        User user = userRepository.findDeletedById(id)
            .orElseThrow(() -> new ResourceNotFoundException("No deleted user found with id: " + id));
        // Native query sets deleted_at = NULL
        userRepository.restoreById(id);
        user.setDeletedAt(null);
        log.info("User {} restored successfully", id);
        return mapToResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllDeletedUsers() {
        log.info("Fetching all soft-deleted users");
        return userRepository.findAllDeleted().stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void hardDeleteUser(Long id) {
        log.info("Hard-deleting user with id: {}", id);
        // Check existence including deleted records before permanent removal
        userRepository.findByIdIncludingDeleted(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        userRepository.hardDeleteById(id);
        log.info("User {} permanently deleted from database", id);
    }

    private UserResponse mapToResponse(User user) {
        return UserResponse.builder()
            .id(user.getId())
            .name(user.getName())
            .email(user.getEmail())
            .department(user.getDepartment())
            .role(user.getRole())
            .createdAt(user.getCreatedAt())
            .updatedAt(user.getUpdatedAt())
            .deletedAt(user.getDeletedAt())
            .deleted(user.getDeletedAt() != null)
            .build();
    }
}
