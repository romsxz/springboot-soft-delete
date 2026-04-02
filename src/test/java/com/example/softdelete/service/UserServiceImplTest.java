package com.example.softdelete.service;

import com.example.softdelete.dto.UserRequest;
import com.example.softdelete.dto.UserResponse;
import com.example.softdelete.entity.User;
import com.example.softdelete.exception.ResourceNotFoundException;
import com.example.softdelete.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserServiceImpl — Unit Tests")
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private User activeUser;
    private User deletedUser;
    private UserRequest userRequest;
    private final LocalDateTime now = LocalDateTime.now();

    @BeforeEach
    void setUp() {
        activeUser = User.builder()
            .id(1L)
            .name("John Doe")
            .email("john.doe@example.com")
            .department("Engineering")
            .role("Software Engineer")
            .build();
        activeUser.setCreatedAt(now.minusDays(10));
        activeUser.setUpdatedAt(now.minusDays(1));

        deletedUser = User.builder()
            .id(2L)
            .name("Jane Doe")
            .email("jane.doe@example.com")
            .department("HR")
            .role("HR Manager")
            .build();
        deletedUser.setCreatedAt(now.minusDays(20));
        deletedUser.setUpdatedAt(now.minusDays(3));
        deletedUser.setDeletedAt(now.minusHours(6));

        userRequest = UserRequest.builder()
            .name("John Doe")
            .email("john.doe@example.com")
            .department("Engineering")
            .role("Software Engineer")
            .build();
    }

    // ─────────────────────────────────────────────────────────
    // CREATE
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("createUser()")
    class CreateUser {

        @Test
        @DisplayName("should save and return a new user with active status")
        void shouldCreateUser() {
            when(userRepository.save(any(User.class))).thenReturn(activeUser);

            UserResponse response = userService.createUser(userRequest);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getName()).isEqualTo("John Doe");
            assertThat(response.getEmail()).isEqualTo("john.doe@example.com");
            assertThat(response.getDepartment()).isEqualTo("Engineering");
            assertThat(response.getRole()).isEqualTo("Software Engineer");
            assertThat(response.isDeleted()).isFalse();
            assertThat(response.getDeletedAt()).isNull();

            verify(userRepository, times(1)).save(any(User.class));
        }
    }

    // ─────────────────────────────────────────────────────────
    // GET ALL ACTIVE
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAllUsers()")
    class GetAllUsers {

        @Test
        @DisplayName("should return a list of active users (soft-deleted excluded by @SQLRestriction)")
        void shouldReturnActiveUsers() {
            when(userRepository.findAll()).thenReturn(List.of(activeUser));

            List<UserResponse> responses = userService.getAllUsers();

            assertThat(responses).hasSize(1);
            assertThat(responses.get(0).getName()).isEqualTo("John Doe");
            assertThat(responses.get(0).isDeleted()).isFalse();
            assertThat(responses.get(0).getDeletedAt()).isNull();

            verify(userRepository, times(1)).findAll();
        }

        @Test
        @DisplayName("should return an empty list when no active users exist")
        void shouldReturnEmptyList() {
            when(userRepository.findAll()).thenReturn(List.of());

            List<UserResponse> responses = userService.getAllUsers();

            assertThat(responses).isEmpty();
            verify(userRepository, times(1)).findAll();
        }
    }

    // ─────────────────────────────────────────────────────────
    // GET BY ID
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getUserById()")
    class GetUserById {

        @Test
        @DisplayName("should return the active user when found")
        void shouldReturnUserWhenFound() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(activeUser));

            UserResponse response = userService.getUserById(1L);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getName()).isEqualTo("John Doe");
            assertThat(response.isDeleted()).isFalse();

            verify(userRepository, times(1)).findById(1L);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when user does not exist or is soft-deleted")
        void shouldThrowWhenUserNotFound() {
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.getUserById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found with id: 99");

            verify(userRepository, times(1)).findById(99L);
        }
    }

    // ─────────────────────────────────────────────────────────
    // UPDATE
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("updateUser()")
    class UpdateUser {

        @Test
        @DisplayName("should update and return the modified user")
        void shouldUpdateUser() {
            UserRequest updateRequest = UserRequest.builder()
                .name("John Updated")
                .email("john.updated@example.com")
                .department("Product")
                .role("Product Manager")
                .build();

            User updatedEntity = User.builder()
                .id(1L)
                .name("John Updated")
                .email("john.updated@example.com")
                .department("Product")
                .role("Product Manager")
                .build();
            updatedEntity.setCreatedAt(now.minusDays(10));
            updatedEntity.setUpdatedAt(now);

            when(userRepository.findById(1L)).thenReturn(Optional.of(activeUser));
            when(userRepository.save(any(User.class))).thenReturn(updatedEntity);

            UserResponse response = userService.updateUser(1L, updateRequest);

            assertThat(response.getName()).isEqualTo("John Updated");
            assertThat(response.getEmail()).isEqualTo("john.updated@example.com");
            assertThat(response.getDepartment()).isEqualTo("Product");
            assertThat(response.getRole()).isEqualTo("Product Manager");
            assertThat(response.isDeleted()).isFalse();

            verify(userRepository, times(1)).findById(1L);
            verify(userRepository, times(1)).save(any(User.class));
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException and skip save when user not found")
        void shouldThrowWhenUserNotFound() {
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.updateUser(99L, userRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found with id: 99");

            verify(userRepository, never()).save(any(User.class));
        }
    }

    // ─────────────────────────────────────────────────────────
    // SOFT DELETE
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("softDeleteUser()")
    class SoftDeleteUser {

        @Test
        @DisplayName("should call repository.delete() which triggers @SQLDelete intercept")
        void shouldSoftDeleteUser() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(activeUser));
            doNothing().when(userRepository).delete(activeUser);

            assertThatCode(() -> userService.softDeleteUser(1L)).doesNotThrowAnyException();

            verify(userRepository, times(1)).findById(1L);
            // delete() is intercepted by @SQLDelete — sets deleted_at instead of removing the row
            verify(userRepository, times(1)).delete(activeUser);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when user not found or already deleted")
        void shouldThrowWhenUserNotFound() {
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.softDeleteUser(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found with id: 99");

            verify(userRepository, never()).delete(any(User.class));
        }
    }

    // ─────────────────────────────────────────────────────────
    // RESTORE
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("restoreUser()")
    class RestoreUser {

        @Test
        @DisplayName("should restore a soft-deleted user and return active response")
        void shouldRestoreDeletedUser() {
            when(userRepository.findDeletedById(2L)).thenReturn(Optional.of(deletedUser));
            doNothing().when(userRepository).restoreById(2L);

            UserResponse response = userService.restoreUser(2L);

            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(2L);
            assertThat(response.getName()).isEqualTo("Jane Doe");
            // After restore, deletedAt is cleared and deleted flag is false
            assertThat(response.getDeletedAt()).isNull();
            assertThat(response.isDeleted()).isFalse();

            verify(userRepository, times(1)).findDeletedById(2L);
            verify(userRepository, times(1)).restoreById(2L);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when no deleted user exists with given id")
        void shouldThrowWhenDeletedUserNotFound() {
            when(userRepository.findDeletedById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.restoreUser(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("No deleted user found with id: 99");

            verify(userRepository, never()).restoreById(anyLong());
        }
    }

    // ─────────────────────────────────────────────────────────
    // GET ALL DELETED
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("getAllDeletedUsers()")
    class GetAllDeletedUsers {

        @Test
        @DisplayName("should return all soft-deleted users with deleted=true and non-null deletedAt")
        void shouldReturnDeletedUsers() {
            when(userRepository.findAllDeleted()).thenReturn(List.of(deletedUser));

            List<UserResponse> responses = userService.getAllDeletedUsers();

            assertThat(responses).hasSize(1);
            assertThat(responses.get(0).getId()).isEqualTo(2L);
            assertThat(responses.get(0).getName()).isEqualTo("Jane Doe");
            assertThat(responses.get(0).isDeleted()).isTrue();
            assertThat(responses.get(0).getDeletedAt()).isNotNull();

            verify(userRepository, times(1)).findAllDeleted();
        }

        @Test
        @DisplayName("should return empty list when no users have been soft-deleted")
        void shouldReturnEmptyListWhenNoneDeleted() {
            when(userRepository.findAllDeleted()).thenReturn(List.of());

            List<UserResponse> responses = userService.getAllDeletedUsers();

            assertThat(responses).isEmpty();
            verify(userRepository, times(1)).findAllDeleted();
        }
    }

    // ─────────────────────────────────────────────────────────
    // HARD DELETE
    // ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("hardDeleteUser()")
    class HardDeleteUser {

        @Test
        @DisplayName("should permanently delete an active user")
        void shouldHardDeleteActiveUser() {
            when(userRepository.findByIdIncludingDeleted(1L)).thenReturn(Optional.of(activeUser));
            doNothing().when(userRepository).hardDeleteById(1L);

            assertThatCode(() -> userService.hardDeleteUser(1L)).doesNotThrowAnyException();

            verify(userRepository, times(1)).findByIdIncludingDeleted(1L);
            verify(userRepository, times(1)).hardDeleteById(1L);
        }

        @Test
        @DisplayName("should permanently delete a previously soft-deleted user")
        void shouldHardDeleteSoftDeletedUser() {
            when(userRepository.findByIdIncludingDeleted(2L)).thenReturn(Optional.of(deletedUser));
            doNothing().when(userRepository).hardDeleteById(2L);

            assertThatCode(() -> userService.hardDeleteUser(2L)).doesNotThrowAnyException();

            verify(userRepository, times(1)).findByIdIncludingDeleted(2L);
            verify(userRepository, times(1)).hardDeleteById(2L);
        }

        @Test
        @DisplayName("should throw ResourceNotFoundException when user does not exist at all")
        void shouldThrowWhenUserNotFound() {
            when(userRepository.findByIdIncludingDeleted(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userService.hardDeleteUser(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found with id: 99");

            verify(userRepository, never()).hardDeleteById(anyLong());
        }
    }
}
