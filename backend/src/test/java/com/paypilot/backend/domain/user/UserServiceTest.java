package com.paypilot.backend.domain.user;

import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.user.dto.CreateUserRequest;
import com.paypilot.backend.domain.user.dto.UpdateUserRequest;
import com.paypilot.backend.domain.user.dto.UpdateUserRoleRequest;
import com.paypilot.backend.domain.user.dto.UpdateUserStatusRequest;
import com.paypilot.backend.domain.user.dto.UserResponse;
import com.paypilot.backend.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.paypilot.backend.domain.audit.AuditLogService;
import java.lang.reflect.Field;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private MerchantRepository merchantRepository;

    @Mock
    private AuditLogService auditLogService;

    private UserService userService;

    private void setUserId(User user, Long id) {
        try {
            Field field = User.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(user, id);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(
                userRepository,
                merchantRepository,
                auditLogService
        );
    }

    @Test
    void getUser_shouldReturnUserResponse() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        User user = new User(
                merchant,
                "owner@test.com",
                "Test Owner",
                UserRole.OWNER
        );

        when(userRepository.findByMerchantIdAndId(1L, 10L))
                .thenReturn(Optional.of(user));

        UserResponse response = userService.getUser(1L, 10L);

        assertEquals("owner@test.com", response.email());
        assertEquals("Test Owner", response.displayName());
        assertEquals(UserRole.OWNER, response.role());
        assertEquals(UserStatus.INVITED, response.status());

        verify(userRepository).findByMerchantIdAndId(1L, 10L);
    }

    @Test
    void getUser_shouldThrowWhenUserDoesNotExist() {
        when(userRepository.findByMerchantIdAndId(1L, 999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.getUser(1L, 999L)
        );

        verify(userRepository).findByMerchantIdAndId(1L, 999L);
    }

    @Test
    void createUser_shouldCreateUserForMerchant() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        CreateUserRequest request = new CreateUserRequest(
                "finance@test.com",
                "Test Finance",
                UserRole.FINANCE
        );

        User savedUser = new User(
                merchant,
                request.email(),
                request.displayName(),
                request.role()
        );
        setUserId(savedUser, 10L);

        when(merchantRepository.findById(1L))
                .thenReturn(Optional.of(merchant));

        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        UserResponse response = userService.createUser(1L, 5L, request);

        assertEquals("finance@test.com", response.email());
        assertEquals("Test Finance", response.displayName());
        assertEquals(UserRole.FINANCE, response.role());
        assertEquals(UserStatus.INVITED, response.status());

        verify(merchantRepository).findById(1L);
        verify(userRepository).save(any(User.class));
        verify(auditLogService).createAuditLog(
                eq(1L),
                eq(5L),
                eq("USER_CREATED"),
                eq("USER"),
                eq(10L),
                eq("User created with role FINANCE"),
                contains("\"role\": \"FINANCE\""),
                isNull(),
                isNull()
        );
    }

    @Test
    void createUser_shouldThrowWhenMerchantDoesNotExist() {
        CreateUserRequest request = new CreateUserRequest(
                "finance@test.com",
                "Test Finance",
                UserRole.FINANCE
        );

        when(merchantRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.createUser(999L, 5L, request)
        );

        verify(merchantRepository).findById(999L);
        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(auditLogService);
    }

    @Test
    void updateUser_shouldUpdateDetails() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        User user = new User(
                merchant,
                "old@test.com",
                "Old Name",
                UserRole.VIEWER
        );

        when(userRepository.findByMerchantIdAndId(1L, 10L))
                .thenReturn(Optional.of(user));

        UpdateUserRequest request = new UpdateUserRequest(
                "new@test.com",
                "New Name"
        );

        UserResponse response = userService.updateUser(
                1L,
                10L,
                5L,
                request
        );

        assertEquals("new@test.com", response.email());
        assertEquals("New Name", response.displayName());

        verify(userRepository).findByMerchantIdAndId(1L, 10L);
        verify(auditLogService).createAuditLog(
                eq(1L),
                eq(5L),
                eq("USER_PROFILE_UPDATED"),
                eq("USER"),
                eq(10L),
                eq("User profile updated"),
                argThat(metadata ->
                        metadata.contains("\"email\"")
                                && metadata.contains("\"displayName\"")
                                && !metadata.contains("new@test.com")
                                && !metadata.contains("New Name")
                ),
                isNull(),
                isNull()
        );
    }

    @Test
    void updateUser_shouldNotCreateAuditLogWhenDetailsAreUnchanged() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        User user = new User(
                merchant,
                "viewer@test.com",
                "Test Viewer",
                UserRole.VIEWER
        );

        var originalUpdatedAt = user.getUpdatedAt();

        when(userRepository.findByMerchantIdAndId(1L, 10L))
                .thenReturn(Optional.of(user));

        UserResponse response = userService.updateUser(
                1L,
                10L,
                5L,
                new UpdateUserRequest(
                        "viewer@test.com",
                        "Test Viewer"
                )
        );

        assertEquals("viewer@test.com", response.email());
        assertEquals("Test Viewer", response.displayName());
        assertEquals(originalUpdatedAt, user.getUpdatedAt());

        verifyNoInteractions(auditLogService);
    }

    @Test
    void updateRole_shouldUpdateUserRole() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        User user = new User(
                merchant,
                "viewer@test.com",
                "Test Viewer",
                UserRole.VIEWER
        );

        when(userRepository.findByMerchantIdAndId(1L, 10L))
                .thenReturn(Optional.of(user));

        UserResponse response = userService.updateRole(
                1L,
                10L,
                5L,
                new UpdateUserRoleRequest(UserRole.FINANCE)
        );

        assertEquals(UserRole.FINANCE, response.role());
        assertEquals(UserRole.FINANCE, user.getRole());

        verify(userRepository).findByMerchantIdAndId(1L, 10L);
        verify(auditLogService).createAuditLog(
                eq(1L),
                eq(5L),
                eq("USER_ROLE_CHANGED"),
                eq("USER"),
                eq(10L),
                eq("User role changed from VIEWER to FINANCE"),
                argThat(metadata ->
                        metadata.contains("\"previousRole\": \"VIEWER\"")
                                && metadata.contains("\"newRole\": \"FINANCE\"")
                ),
                isNull(),
                isNull()
        );
    }

    @Test
    void updateRole_shouldNotCreateAuditLogWhenRoleIsUnchanged() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        User user = new User(
                merchant,
                "viewer@test.com",
                "Test Viewer",
                UserRole.VIEWER
        );

        var originalUpdatedAt = user.getUpdatedAt();

        when(userRepository.findByMerchantIdAndId(1L, 10L))
                .thenReturn(Optional.of(user));

        UserResponse response = userService.updateRole(
                1L,
                10L,
                5L,
                new UpdateUserRoleRequest(UserRole.VIEWER)
        );

        assertEquals(UserRole.VIEWER, response.role());
        assertEquals(originalUpdatedAt, user.getUpdatedAt());

        verifyNoInteractions(auditLogService);
    }

    @Test
    void updateStatus_shouldUpdateUserStatusAndCreateAuditLog() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        User user = new User(
                merchant,
                "viewer@test.com",
                "Test Viewer",
                UserRole.VIEWER
        );

        when(userRepository.findByMerchantIdAndId(1L, 10L))
                .thenReturn(Optional.of(user));

        UserResponse response = userService.updateStatus(
                1L,
                10L,
                5L,
                new UpdateUserStatusRequest(UserStatus.ACTIVE)
        );

        assertEquals(UserStatus.ACTIVE, response.status());
        assertEquals(UserStatus.ACTIVE, user.getStatus());

        verify(auditLogService).createAuditLog(
                eq(1L),
                eq(5L),
                eq("USER_STATUS_CHANGED"),
                eq("USER"),
                eq(10L),
                contains("INVITED"),
                contains("previousStatus"),
                isNull(),
                isNull()
        );

        verify(userRepository).findByMerchantIdAndId(1L, 10L);
    }

    @Test
    void updateStatus_shouldThrowWhenUserDoesNotExist() {
        when(userRepository.findByMerchantIdAndId(1L, 999L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> userService.updateStatus(
                        1L,
                        999L,
                        5L,
                        new UpdateUserStatusRequest(UserStatus.ACTIVE)
                )
        );

        verify(userRepository).findByMerchantIdAndId(1L, 999L);
    }

    @Test
    void updateStatus_shouldNotCreateAuditLogWhenStatusIsUnchanged() {
        Merchant merchant = new Merchant(
                "acc_test_123",
                "Test Business",
                "IN",
                "INR",
                "Asia/Kolkata"
        );

        User user = new User(
                merchant,
                "viewer@test.com",
                "Test Viewer",
                UserRole.VIEWER
        );

        when(userRepository.findByMerchantIdAndId(1L, 10L))
                .thenReturn(Optional.of(user));

        UserResponse response = userService.updateStatus(
                1L,
                10L,
                5L,
                new UpdateUserStatusRequest(UserStatus.INVITED)
        );

        assertEquals(UserStatus.INVITED, response.status());

        verifyNoInteractions(auditLogService);
    }
}