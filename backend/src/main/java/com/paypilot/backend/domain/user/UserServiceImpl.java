package com.paypilot.backend.domain.user;

import com.paypilot.backend.domain.audit.AuditLogService;
import com.paypilot.backend.domain.merchant.Merchant;
import com.paypilot.backend.domain.merchant.MerchantRepository;
import com.paypilot.backend.domain.user.dto.CreateUserRequest;
import com.paypilot.backend.domain.user.dto.UpdateUserRequest;
import com.paypilot.backend.domain.user.dto.UpdateUserRoleRequest;
import com.paypilot.backend.domain.user.dto.UpdateUserStatusRequest;
import com.paypilot.backend.domain.user.dto.UserResponse;
import com.paypilot.backend.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final AuditLogService auditLogService;

    public UserServiceImpl(
            UserRepository userRepository,
            MerchantRepository merchantRepository,
            AuditLogService auditLogService
    ) {
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.auditLogService = auditLogService;
    }

    @Override
    public UserResponse getUser(Long merchantId, Long userId) {
        User user = findUser(merchantId, userId);
        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse createUser(
            Long merchantId,
            Long actorUserId,
            CreateUserRequest request
    ) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Merchant not found: " + merchantId
                ));

        User user = new User(
                merchant,
                request.email(),
                request.displayName(),
                request.role()
        );

        User savedUser = userRepository.save(user);

        String metadata = """
            {
              "role": "%s",
              "status": "%s"
            }
            """.formatted(
                savedUser.getRole(),
                savedUser.getStatus()
        );

        auditLogService.createAuditLog(
                merchantId,
                actorUserId,
                "USER_CREATED",
                "USER",
                savedUser.getId(),
                "User created with role " + savedUser.getRole(),
                metadata,
                null,
                null
        );

        return UserResponse.from(savedUser);
    }

    @Override
    @Transactional
    public UserResponse updateUser(
            Long merchantId,
            Long userId,
            Long actorUserId,
            UpdateUserRequest request
    ) {
        User user = findUser(merchantId, userId);

        boolean emailChanged =
                !Objects.equals(user.getEmail(), request.email());

        boolean displayNameChanged =
                !Objects.equals(user.getDisplayName(), request.displayName());

        if (emailChanged || displayNameChanged) {

            StringBuilder changedFields = new StringBuilder();

            if (emailChanged) {
                changedFields.append("\"email\"");
            }

            if (displayNameChanged) {
                if (!changedFields.isEmpty()) {
                    changedFields.append(", ");
                }
                changedFields.append("\"displayName\"");
            }

            user.updateDetails(
                    request.email(),
                    request.displayName()
            );

            String metadata = """
                {
                  "changedFields": [%s]
                }
                """.formatted(changedFields);

            auditLogService.createAuditLog(
                    merchantId,
                    actorUserId,
                    "USER_PROFILE_UPDATED",
                    "USER",
                    userId,
                    "User profile updated",
                    metadata,
                    null,
                    null
            );
        }

        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse updateRole(
            Long merchantId,
            Long userId,
            Long actorUserId,
            UpdateUserRoleRequest request
    ) {
        User user = findUser(merchantId, userId);

        UserRole previousRole = user.getRole();
        UserRole newRole = request.role();

        if (previousRole != newRole) {
            user.updateRole(newRole);

            String metadata = """
                {
                  "previousRole": "%s",
                  "newRole": "%s"
                }
                """.formatted(previousRole, newRole);

            auditLogService.createAuditLog(
                    merchantId,
                    actorUserId,
                    "USER_ROLE_CHANGED",
                    "USER",
                    userId,
                    "User role changed from "
                            + previousRole + " to " + newRole,
                    metadata,
                    null,
                    null
            );
        }

        return UserResponse.from(user);
    }

    @Override
    @Transactional
    public UserResponse updateStatus(
            Long merchantId,
            Long userId,
            Long actorUserId,
            UpdateUserStatusRequest request
    ) {
        User user = findUser(merchantId, userId);

        UserStatus previousStatus = user.getStatus();
        UserStatus newStatus = request.status();

        if (previousStatus != newStatus) {
            user.updateStatus(newStatus);

            String metadata = """
                    {
                      "previousStatus": "%s",
                      "newStatus": "%s"
                    }
                    """.formatted(previousStatus, newStatus);

            auditLogService.createAuditLog(
                    merchantId,
                    actorUserId,
                    "USER_STATUS_CHANGED",
                    "USER",
                    userId,
                    "User status changed from "
                            + previousStatus + " to " + newStatus,
                    metadata,
                    null,
                    null
            );
        }

        return UserResponse.from(user);
    }

    private User findUser(Long merchantId, Long userId) {
        return userRepository.findByMerchantIdAndId(merchantId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found: " + userId
                ));
    }
}