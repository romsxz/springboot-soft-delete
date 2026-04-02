package com.example.softdelete.service;

import com.example.softdelete.dto.UserRequest;
import com.example.softdelete.dto.UserResponse;

import java.util.List;

public interface UserService {

    UserResponse createUser(UserRequest request);

    List<UserResponse> getAllUsers();

    UserResponse getUserById(Long id);

    UserResponse updateUser(Long id, UserRequest request);

    /**
     * Logically deletes the user by setting deleted_at timestamp.
     * The database record is preserved. Triggers @SQLDelete intercept.
     */
    void softDeleteUser(Long id);

    /**
     * Restores a soft-deleted user by clearing deleted_at.
     * Throws ResourceNotFoundException if no deleted user exists with the given id.
     */
    UserResponse restoreUser(Long id);

    /**
     * Returns all users that have been soft-deleted.
     */
    List<UserResponse> getAllDeletedUsers();

    /**
     * Permanently removes the user record from the database.
     * Works on both active and already soft-deleted users.
     */
    void hardDeleteUser(Long id);
}
