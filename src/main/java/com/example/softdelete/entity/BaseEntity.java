package com.example.softdelete.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Abstract base entity providing standard audit columns for all entities.
 * Uses Spring Data JPA Auditing to automatically populate createdAt and updatedAt.
 * The deletedAt field is used by the soft delete pattern — null means active,
 * a non-null timestamp means the record has been logically deleted.
 */
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public abstract class BaseEntity {

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * Soft delete marker. NULL = active record. NOT NULL = logically deleted.
     * Set automatically by @SQLDelete when repository.delete() is called.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
