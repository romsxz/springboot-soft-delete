package com.example.softdelete.repository;

import com.example.softdelete.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * User repository with custom native queries to bypass @SQLRestriction
 * when intentionally accessing soft-deleted records.
 *
 * Standard Spring Data methods (findAll, findById, etc.) automatically
 * apply the @SQLRestriction filter — only active (non-deleted) records
 * are returned. Native queries must be used when accessing deleted rows.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds any user by ID regardless of deletion status.
     * Bypasses @SQLRestriction via native SQL.
     */
    @Query(value = "SELECT * FROM users WHERE id = :id", nativeQuery = true)
    Optional<User> findByIdIncludingDeleted(@Param("id") Long id);

    /**
     * Returns all soft-deleted users (deleted_at IS NOT NULL).
     * Bypasses @SQLRestriction via native SQL.
     */
    @Query(value = "SELECT * FROM users WHERE deleted_at IS NOT NULL", nativeQuery = true)
    List<User> findAllDeleted();

    /**
     * Finds a specific soft-deleted user by ID.
     * Returns empty if the user is active or does not exist.
     */
    @Query(value = "SELECT * FROM users WHERE id = :id AND deleted_at IS NOT NULL", nativeQuery = true)
    Optional<User> findDeletedById(@Param("id") Long id);

    /**
     * Restores a soft-deleted user by setting deleted_at back to NULL.
     * Also updates updated_at to reflect the restoration timestamp.
     */
    @Modifying
    @Transactional
    @Query(value = "UPDATE users SET deleted_at = NULL, updated_at = CURRENT_TIMESTAMP WHERE id = :id", nativeQuery = true)
    void restoreById(@Param("id") Long id);

    /**
     * Permanently removes a user from the database.
     * Works on both active and soft-deleted records. This action is irreversible.
     */
    @Modifying
    @Transactional
    @Query(value = "DELETE FROM users WHERE id = :id", nativeQuery = true)
    void hardDeleteById(@Param("id") Long id);
}
