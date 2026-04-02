package com.example.softdelete.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

/**
 * User entity demonstrating the industry-standard soft delete (logical deletion) pattern.
 *
 * Key annotations:
 *
 * @SQLDelete — Overrides Hibernate's DELETE SQL. Instead of removing the row,
 *   it sets deleted_at = CURRENT_TIMESTAMP, making the record logically deleted.
 *
 * @SQLRestriction — Appends a WHERE clause to ALL Hibernate-generated queries
 *   (findAll, findById, JPQL, etc.) ensuring soft-deleted records are invisible
 *   to normal operations. Native queries bypass this filter intentionally.
 */
@Entity
@Table(name = "users")
@SQLDelete(sql = "UPDATE users SET deleted_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP WHERE id = ?")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "department")
    private String department;

    @Column(name = "role")
    private String role;
}
